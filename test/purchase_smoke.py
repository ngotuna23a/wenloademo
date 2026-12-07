"""Buy-now HTTP/database checks against the disposable local verification instance."""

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

    passed = 0

    def check(name, condition):
        nonlocal passed
        assert condition, name
        passed += 1
        print("PASS " + name)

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
    try:
        status, _, detail = request("/products?id=" + str(product))
        check("detail exposes buy now and add buttons", status == 200 and 'value="buy"' in detail and 'value="add"' in detail)
        token = field(detail, "csrfToken")
        status, _, _ = request("/products", {"action": "buy", "id": product, "quantity": 1, "csrfToken": "wrong"})
        check("buy now requires CSRF", status == 403)
        status, _, _ = request("/products?action=buy&id=" + str(product) + "&quantity=1")
        check("GET buy mutation rejected", status == 405)
        status, _, body = request("/products", {"action": "add", "id": product, "quantity": 2, "csrfToken": token}, {"Accept": "application/json"})
        check("AJAX add returns cart count", status == 200 and body == '{"count":2}')
        status, headers, _ = request("/products", {"action": "buy", "id": product, "quantity": 1, "csrfToken": token})
        check("buy now redirects straight to checkout", status == 302 and headers.get("Location", "").endswith("checkout"))
        status, headers, _ = request("/checkout")
        check("guest checkout requests login", status == 302 and "login?next=checkout" in headers.get("Location", ""))
        status, _, login = request("/login?next=checkout")
        check("login removed continue shopping link", status == 200 and "Tiếp tục xem sản phẩm" not in login)
        status, headers, _ = request("/login", {"email": email, "password": password, "next": "checkout", "csrfToken": field(login, "csrfToken")})
        check("login resumes checkout", status == 302 and headers.get("Location", "").endswith("checkout"))
        status, _, checkout = request("/checkout")
        check("direct selection survives login with exact quantity", status == 200 and "Số lượng 1" in checkout and "Số lượng 2" not in checkout)
        check("login retains two cart units", sql("SELECT quantity FROM customer_cart WHERE customer_id=" + str(customer) + " AND product_id=" + str(product)) == "2")
        confirm = {"csrfToken": field(checkout, "csrfToken"), "requestKey": field(checkout, "requestKey"),
                   "recipient": "Buy Tester", "phone": "0912345678", "address": "Quang Trung Ha Dong"}
        status, headers, _ = request("/checkout", confirm)
        check("direct purchase creates order", status == 302 and "/orders?id=" in headers.get("Location", ""))
        order = int(sql("SELECT id FROM orders WHERE customer_id=" + str(customer)))
        check("order consumes one inventory unit", sql("SELECT stock,sales_count FROM products WHERE id=" + str(product)) == str(stock - 1) + "\t" + str(sales + 1))
        check("direct purchase preserves same product cart quantity", sql("SELECT quantity FROM customer_cart WHERE customer_id=" + str(customer) + " AND product_id=" + str(product)) == "2")
        check("order snapshot uses exactly one unit", sql("SELECT quantity FROM order_items WHERE order_id=" + str(order)) == "1")
        status, _, _ = request("/checkout", confirm)
        check("confirmation replay remains idempotent", status == 302 and sql("SELECT COUNT(*) FROM orders WHERE customer_id=" + str(customer)) == "1" and sql("SELECT stock FROM products WHERE id=" + str(product)) == str(stock - 1))
        status, _, _ = request("/orders", {"action": "cancel", "id": order, "csrfToken": confirm["csrfToken"]})
        check("customer cancellation restores stock once", status == 302 and sql("SELECT stock,sales_count FROM products WHERE id=" + str(product)) == str(stock) + "\t" + str(sales))
        status, _, detail = request("/products?id=" + str(product))
        token = field(detail, "csrfToken")
        status, _, _ = request("/products", {"action": "buy", "id": product, "quantity": 1, "csrfToken": token})
        status, _, checkout = request("/checkout")
        changed = dict(confirm, csrfToken=field(checkout, "csrfToken"), requestKey=field(checkout, "requestKey"))
        sql("UPDATE products SET price=price+1000 WHERE id=" + str(product))
        status, _, _ = request("/checkout", changed)
        check("price change blocks stale buy now confirmation", status == 409 and sql("SELECT COUNT(*) FROM orders WHERE customer_id=" + str(customer)) == "1")
        sql("UPDATE products SET price=" + str(original_price) + ",stock=0 WHERE id=" + str(product))
        status, _, _ = request("/products", {"action": "buy", "id": product, "quantity": 1, "csrfToken": token})
        check("sold out buy now is rejected", status == 409)
        print("RESULT " + str(passed) + " PASS, 0 FAIL")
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
