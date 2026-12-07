"""Promotion HTTP/database checks on the disposable verification instance only."""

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
from pathlib import Path
from html.parser import HTMLParser
from http_smoke import Catalog


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, request, fp, code, message, headers, url):
        return None


class EditForm(HTMLParser):
    def __init__(self, document):
        super().__init__()
        self.values = {}
        self.textarea = None
        self.feed(document)

    def handle_starttag(self, tag, attributes):
        attrs = dict(attributes)
        if tag == "input" and attrs.get("name"):
            if attrs.get("type") == "checkbox" and "checked" not in attrs:
                return
            self.values[attrs["name"]] = attrs.get("value", "")
        if tag == "textarea":
            self.textarea = attrs.get("name")
            self.values[self.textarea] = ""

    def handle_data(self, data):
        if self.textarea:
            self.values[self.textarea] += data

    def handle_endtag(self, tag):
        if tag == "textarea":
            self.textarea = None


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--disposable-db", action="store_true", required=True)
    parser.parse_args()
    base = "http://127.0.0.1:18081/Webbanloa"
    database = "webloa_redesign_verify"
    passed = 0

    def sql(query):
        result = subprocess.run([r"C:\xampp\mysql\bin\mysql.exe", "--no-defaults", "--protocol=TCP",
                                 "--host=127.0.0.1", "--port=13316", "--user=root", "--batch",
                                 "--skip-column-names", "--default-character-set=utf8mb4", database, "-e", query],
                                capture_output=True, encoding="utf-8")
        assert result.returncode == 0, "Disposable database query failed"
        return result.stdout.strip()

    def browser():
        return urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()), NoRedirect())

    def request(client, path, values=None):
        data = urllib.parse.urlencode(values, doseq=True).encode() if values is not None else None
        try:
            response = client.open(base + path, data=data, timeout=15)
        except urllib.error.HTTPError as failure:
            response = failure
        with response:
            return response.code, response.headers, response.read().decode("utf-8")

    def field(document, name):
        match = re.search(r'name="' + name + r'" value="([^"]+)"', document)
        assert match, "Missing field " + name
        return html.unescape(match.group(1))

    def check(name, condition):
        nonlocal passed
        assert condition, name
        passed += 1
        print("PASS " + name)

    manager, customer = browser(), browser()
    _, _, login = request(manager, "/login")
    assert request(manager, "/login", dict(username="managerdemo", password="manager123", csrfToken=field(login, "csrfToken")))[0] == 302
    product = 1
    snapshot = sql("SELECT price,discount_percent,admin_version,stock,sales_count FROM products WHERE id=1").split("\t")
    price, discount, version, stock, sales = map(int, snapshot)
    marker = secrets.token_hex(10)
    email = marker + "@example.test"
    password = secrets.token_urlsafe(20)
    salt = secrets.token_bytes(16)
    digest = hashlib.pbkdf2_hmac("sha256", password.encode(), salt, 100000)
    encoded = "100000:" + base64.b64encode(salt).decode() + ":" + base64.b64encode(digest).decode()
    sql("INSERT INTO accounts(email,display_name,role,password_hash) VALUES ('" + email + "','Promotion Test','CUSTOMER','" + encoded + "')")
    owner = sql("SELECT id FROM accounts WHERE email='" + email + "'")

    def edit(percent, base_price=None):
        status, _, document = request(manager, "/admin/products?id=1")
        assert status == 200
        form = EditForm(document).values
        form["discountPercent"] = str(percent)
        if base_price is not None:
            form["price"] = str(base_price)
        return request(manager, "/admin/products", form)

    try:
        check("seed promotions are persisted between five and fifteen percent", sql("SELECT COUNT(*) FROM products WHERE (id<=15 OR catalog_key IS NOT NULL) AND discount_percent BETWEEN 5 AND 15") == "36")
        before = sql("SELECT discount_percent,admin_version FROM products WHERE id=1")
        status, _, document = edit(101)
        check("invalid promotion preserves database and optimistic version", status == 400 and sql("SELECT discount_percent,admin_version FROM products WHERE id=1") == before and field(document, "version") == str(version))
        check("manager saves original price and promotion", edit(15, 1001)[0] == 302 and sql("SELECT price,discount_percent FROM products WHERE id=1") == "1001\t15")
        status, _, detail = request(customer, "/products?id=1")
        check("detail displays discount original and effective prices with stock", status == 200 and "15%" in detail and "1.001" in detail and "850" in detail and str(stock) in detail)
        token = field(detail, "csrfToken")
        sale = "FLOOR(price*(100-discount_percent)/100)"
        status, _, catalog = request(customer, "/products?sort_order=asc")
        expected = [int(row) for row in sql("SELECT id FROM products WHERE active=1 ORDER BY " + sale + " ASC,id ASC LIMIT 12").splitlines()]
        check("catalog sorting uses promotional price", status == 200 and Catalog(catalog).products == expected)
        status, _, catalog = request(customer, "/products?min_price=850&max_price=850")
        expected = [int(row) for row in sql("SELECT id FROM products WHERE active=1 AND " + sale + "=850 ORDER BY " + sale + " DESC,id ASC LIMIT 12").splitlines()]
        check("catalog price filter uses promotional price", status == 200 and Catalog(catalog).products == expected and product in expected)
        assert request(customer, "/products", dict(action="add", id=product, quantity=2, csrfToken=token))[0] == 302
        assert request(customer, "/products", dict(action="buy", id=product, quantity=1, csrfToken=token))[0] == 302
        _, _, login = request(customer, "/login?next=checkout")
        assert request(customer, "/login", dict(email=email, password=password, next="checkout", csrfToken=field(login, "csrfToken")))[0] == 302
        _, _, checkout = request(customer, "/checkout")
        confirm = dict(csrfToken=field(checkout, "csrfToken"), requestKey=field(checkout, "requestKey"), recipient="Promotion Tester", phone="0912345678", address="Quang Trung Ha Dong")
        status, _, _ = request(customer, "/checkout", confirm)
        order = sql("SELECT id FROM orders WHERE customer_id=" + owner)
        check("direct purchase snapshots discounted price and keeps cart", status == 302 and sql("SELECT unit_price,quantity FROM order_items WHERE order_id=" + order) == "850\t1" and sql("SELECT quantity FROM customer_cart WHERE customer_id=" + owner) == "2")
        status, _, _ = request(customer, "/checkout", confirm)
        check("promotional checkout replay reserves stock once", status == 302 and sql("SELECT COUNT(*) FROM orders WHERE customer_id=" + owner) == "1" and sql("SELECT stock FROM products WHERE id=1") == str(stock - 1))
        check("manager can disable promotion", edit(0)[0] == 302 and sql("SELECT discount_percent FROM products WHERE id=1") == "0")
        saved_promotions = sql("SELECT id,discount_percent FROM products ORDER BY id")
        result = subprocess.run([r"C:\xampp\mysql\bin\mysql.exe", "--no-defaults", "--protocol=TCP",
                                 "--host=127.0.0.1", "--port=13316", "--user=root", database],
                                input=Path("sql/008-product-promotions.sql").read_bytes(), capture_output=True)
        check("migration rerun preserves disabled and existing promotions", result.returncode == 0 and sql("SELECT id,discount_percent FROM products ORDER BY id") == saved_promotions)
        check("existing order price survives promotion changes", sql("SELECT unit_price FROM order_items WHERE order_id=" + order) == "850")
        _, _, detail = request(customer, "/products?id=1")
        assert request(customer, "/products", dict(action="buy", id=1, quantity=1, csrfToken=field(detail, "csrfToken")))[0] == 302
        _, _, checkout = request(customer, "/checkout")
        stale = dict(confirm, csrfToken=field(checkout, "csrfToken"), requestKey=field(checkout, "requestKey"))
        assert edit(10)[0] == 302
        check("promotion change blocks stale confirmation", request(customer, "/checkout", stale)[0] == 409)
        _, _, cart = request(customer, "/products?action=cart")
        status, _, _ = request(customer, "/products", dict(action="checkout", selected_items="1", quantity_1="2", csrfToken=field(cart, "csrfToken")))
        assert status == 302
        _, _, checkout = request(customer, "/checkout")
        cart_confirm = dict(confirm, csrfToken=field(checkout, "csrfToken"), requestKey=field(checkout, "requestKey"))
        status, _, _ = request(customer, "/checkout", cart_confirm)
        latest = sql("SELECT id FROM orders WHERE customer_id=" + owner + " ORDER BY id DESC LIMIT 1")
        check("cart purchase uses current promotion and consumes selected quantity", status == 302 and sql("SELECT unit_price,quantity FROM order_items WHERE order_id=" + latest) == "900\t2" and sql("SELECT COUNT(*) FROM customer_cart WHERE customer_id=" + owner) == "0")
        print("RESULT " + str(passed) + " PASS, 0 FAIL")
    finally:
        sql("DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE customer_id=" + owner + ")")
        sql("DELETE FROM orders WHERE customer_id=" + owner)
        sql("DELETE FROM inventory_movements WHERE actor_id=" + owner)
        sql("DELETE FROM accounts WHERE id=" + owner)
        sql("UPDATE products SET price=" + str(price) + ",discount_percent=" + str(discount) + ",admin_version=" + str(version) + ",stock=" + str(stock) + ",sales_count=" + str(sales) + " WHERE id=1")
        print("RESTORED disposable promotion fixtures")


if __name__ == "__main__":
    main()

