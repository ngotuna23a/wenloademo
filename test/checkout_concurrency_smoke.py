"""Race the last unit and simultaneous checkout replay on the disposable instance."""

from concurrent.futures import ThreadPoolExecutor
import argparse
import base64
import hashlib
import html
import http.cookiejar
import re
import secrets
import subprocess
import urllib.error
import urllib.parse
import urllib.request


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--disposable-db", action="store_true", required=True)
    args = parser.parse_args()
    base = "http://127.0.0.1:18081/Webbanloa"
    database = "webloa_redesign_verify"
    client = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()), NoRedirect())

    def sql(query):
        result = subprocess.run([r"C:\xampp\mysql\bin\mysql.exe", "--no-defaults", "--protocol=TCP",
                                 "--host=127.0.0.1", "--port=13316", "--user=root", "--batch",
                                 "--skip-column-names", "--default-character-set=utf8mb4", database, "-e", query],
                                capture_output=True, encoding="utf-8")
        assert result.returncode == 0, "Disposable DB query failed"
        return result.stdout.strip()

    def request(path, data=None, headers=None):
        body = urllib.parse.urlencode(data, doseq=True).encode() if data is not None else None
        req = urllib.request.Request(base + path, data=body, headers=headers or {})
        try:
            response = client.open(req, timeout=15)
        except urllib.error.HTTPError as error:
            response = error
        with response:
            return response.code, response.headers, response.read().decode("utf-8")

    def field(body, name):
        match = re.search(r'name="' + name + r'" value="([^"]+)"', body)
        assert match, "Missing form field " + name
        return html.unescape(match.group(1))

    marker = secrets.token_hex(10)
    email = marker + "@example.test"
    password = secrets.token_urlsafe(20)
    salt = secrets.token_bytes(16)
    digest = hashlib.pbkdf2_hmac("sha256", password.encode(), salt, 100000)
    encoded = "100000:" + base64.b64encode(salt).decode() + ":" + base64.b64encode(digest).decode()
    sql("INSERT INTO accounts(email,display_name,role,password_hash) VALUES ('" + email + "','Buy Test','CUSTOMER','" + encoded + "')")
    customer = int(sql("SELECT id FROM accounts WHERE email='" + email + "'"))
    product, stock, sales = map(int, sql("SELECT id,stock,sales_count FROM products WHERE active=1 AND stock>=3 ORDER BY id DESC LIMIT 1").split("\t"))
    original_price = int(sql("SELECT price FROM products WHERE id=" + str(product)))

    def buyer():
        nonlocal client
        client = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()), NoRedirect())
        login_page = request('/login')[2]
        assert request('/login', dict(email=email, password=password,
                                     csrfToken=field(login_page, 'csrfToken')))[0] == 302
        detail = request('/products?id=' + str(product))[2]
        assert request('/products', dict(action='buy', id=product, quantity=1,
                                        csrfToken=field(detail, 'csrfToken')))[0] == 302
        checkout = request('/checkout')[2]
        return client, dict(csrfToken=field(checkout, 'csrfToken'), requestKey=field(checkout, 'requestKey'),
                            recipient='Concurrency QA', phone='0900000000', address='Disposable fixture',
                            paymentMethod='COD')

    def confirm_prepared(pair):
        opener, values = pair
        req = urllib.request.Request(base + '/checkout', data=urllib.parse.urlencode(values).encode())
        try:
            response = opener.open(req, timeout=20)
        except urllib.error.HTTPError as error:
            response = error
        with response:
            return response.status, response.headers.get('Location', '')

    try:
        sql('UPDATE products SET stock=1 WHERE id=' + str(product))
        buyers = [buyer(), buyer()]
        with ThreadPoolExecutor(max_workers=2) as pool:
            results = list(pool.map(confirm_prepared, buyers))
        assert sorted(result[0] for result in results) == [302, 409], results
        assert sql('SELECT stock FROM products WHERE id=' + str(product)) == '0'
        assert sql('SELECT COUNT(*) FROM orders WHERE customer_id=' + str(customer)) == '1'
        print('PASS two sessions compete for last unit, one order and nonnegative stock')
        sql('UPDATE products SET stock=1 WHERE id=' + str(product))
        retry = buyer()
        with ThreadPoolExecutor(max_workers=2) as pool:
            results = list(pool.map(confirm_prepared, [retry, retry]))
        assert all(result[0] == 302 for result in results) and results[0][1] == results[1][1], results
        assert sql('SELECT COUNT(*) FROM orders WHERE customer_id=' + str(customer)) == '2'
        assert sql('SELECT stock FROM products WHERE id=' + str(product)) == '0'
        print('PASS simultaneous checkout replay creates one order and reserves once')
    finally:
        owner = str(customer)
        sql("DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE customer_id=" + owner + ")")
        sql("DELETE FROM orders WHERE customer_id=" + owner)
        sql("DELETE FROM inventory_movements WHERE actor_id=" + owner)
        sql("DELETE FROM accounts WHERE id=" + owner)
        sql("UPDATE products SET stock=" + str(stock) + ",sales_count=" + str(sales) + ",price=" + str(original_price) + " WHERE id=" + str(product))
        print("RESTORED disposable purchase fixtures")


if __name__ == "__main__":
    main()
