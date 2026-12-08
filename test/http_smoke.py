"""HTTP + MariaDB regression checks. Mutates/restores a disposable localhost DB only."""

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
from html.parser import HTMLParser


class Catalog(HTMLParser):
    """Read user-visible product order and values submitted by each filter form."""

    def __init__(self, document):
        super().__init__()
        self.products = []
        self.forms = []
        self.form = None
        self.select = None
        self.in_product = False
        self.got_product = False
        self.in_title = False
        self.feed(document)

    def handle_starttag(self, tag, attributes):
        attrs = dict(attributes)
        if tag == "article":
            self.in_product = "product-item" in attrs.get("class", "").split()
            self.got_product = False
        elif tag == "h3" and self.in_product:
            self.in_title = True
        elif tag == "a" and self.in_product and not self.got_product:
            product_id = urllib.parse.parse_qs(urllib.parse.urlparse(attrs.get("href", "")).query).get("id")
            if product_id:
                self.products.append(int(product_id[0]))
                self.got_product = True
        elif tag == "form":
            self.form = {}
        elif tag == "input" and self.form is not None and attrs.get("name"):
            self.form[attrs["name"]] = attrs.get("value", "")
        elif tag == "select" and self.form is not None:
            self.select = attrs.get("name")
        elif tag == "option" and self.form is not None and self.select:
            if self.select not in self.form or "selected" in attrs:
                self.form[self.select] = attrs.get("value", "")

    def handle_endtag(self, tag):
        if tag == "article":
            self.in_product = False
        elif tag == "h3":
            self.in_title = False
        elif tag == "select":
            self.select = None
        elif tag == "form" and self.form is not None:
            self.forms.append(self.form)
            self.form = None


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--url", required=True, help="Disposable app URL, e.g. http://127.0.0.1:18080/Webbanloa")
    parser.add_argument("--mysql-bin", required=True)
    parser.add_argument("--port", type=int, default=13316)
    parser.add_argument("--database", default="webloa", help="Name of the disposable seeded database")
    parser.add_argument("--disposable-db", action="store_true", help="Explicitly authorize temporary test data mutations")
    args = parser.parse_args()
    parsed = urllib.parse.urlparse(args.url)
    if not args.disposable_db:
        parser.error("--disposable-db is required; this test changes fixture data")
    if parsed.scheme != "http" or parsed.hostname != "127.0.0.1" or parsed.port is None:
        parser.error("Provide an explicit port on disposable http://127.0.0.1")
    if args.port != 13316:
        parser.error("Only disposable MariaDB port 13316 is allowed")
    if parsed.username or parsed.password or parsed.query or parsed.fragment:
        parser.error("URL must not contain credentials, query or fragment")
    if not re.fullmatch(r"[A-Za-z][A-Za-z0-9_]{0,63}", args.database):
        parser.error("Database name must contain only letters, digits and underscores")

    def sql(query):
        process = subprocess.run(
            [args.mysql_bin, "--no-defaults", "--protocol=TCP", "-h127.0.0.1", "-P" + str(args.port), "-uroot",
             "--batch", "--skip-column-names", "--default-character-set=utf8mb4", args.database, "-e", query],
            stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=False, encoding="utf-8")
        if process.returncode:
            raise AssertionError("Disposable database command failed (details suppressed)")
        return process.stdout.strip()

    def browser():
        return urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()), NoRedirect())

    opener = browser()
    base = args.url.rstrip("/")

    def request(params=None, post=False, path="/products", client=None):
        encoded = urllib.parse.urlencode(params or {}, doseq=True)
        url = base + path + ("?" + encoded if encoded and not post else "")
        req = urllib.request.Request(url, data=encoded.encode("utf-8") if post else None)
        try:
            response = (client or opener).open(req, timeout=15)
        except urllib.error.HTTPError as error:
            response = error
        with response:
            return response.code, response.headers, response.read().decode("utf-8")

    passed = 0

    def check(name, condition):
        nonlocal passed
        if not condition:
            raise AssertionError(name)
        passed += 1
        print("PASS " + name)

    def post(action, **params):
        return request(dict(action=action, csrfToken=token, **params), post=True)

    def cart_body():
        status, _, body = request({"action": "cart"})
        if status != 200:
            raise AssertionError("Cart page unavailable")
        return body

    def sales(product_id):
        return int(sql("SELECT sales_count FROM products WHERE id=" + str(product_id)))

    def stock(product_id):
        return int(sql("SELECT stock FROM products WHERE id=" + str(product_id)))

    def field(body, name):
        match = re.search(r'name="' + name + r'" value="([^"]+)"', body)
        if not match:
            raise AssertionError("Missing form field " + name)
        return html.unescape(match.group(1))

    marker = secrets.token_hex(10)
    password = secrets.token_urlsafe(22)
    salt = secrets.token_bytes(16)
    digest = hashlib.pbkdf2_hmac("sha256", password.encode(), salt, 100000)
    encoded_hash = "100000:" + base64.b64encode(salt).decode() + ":" + base64.b64encode(digest).decode()
    accounts = []
    def login(client, suffix, role, next_page):
        email = marker + suffix + "@example.test"
        sql("INSERT INTO accounts(email,display_name,role,password_hash) VALUES ('" + email
            + "','HTTP Test','" + role + "','" + encoded_hash + "')")
        accounts.append(email)
        status, _, login_form = request(path="/login", client=client)
        assert status == 200
        status, headers, _ = request(dict(email=email, password=password, next=next_page,
                                          csrfToken=field(login_form, "csrfToken")), post=True, path="/login", client=client)
        assert status == 302, "Fixture login failed"
        return headers["Location"]

    original_sales = sql("SELECT id,sales_count,stock FROM products WHERE id IN (1,2,3) ORDER BY id")
    original_text = sql("SELECT HEX(name),HEX(image_url) FROM products WHERE id=4").split("\t")
    original_price = int(sql("SELECT price FROM products WHERE id=1"))
    discount = int(sql("SELECT discount_percent FROM products WHERE id=1"))
    if len(original_sales.splitlines()) != 3 or len(original_text) != 2:
        raise AssertionError("Expected seeded disposable fixtures are missing")
    try:
        sql("UPDATE products SET stock=20 WHERE id IN (1,2,3)")
        status, _, body = request()
        expected_catalog = [int(value) for value in sql("SELECT id FROM products WHERE active=1 ORDER BY sales_count DESC,id ASC").splitlines()]
        check("catalog responds with UTF-8 seeded content", status == 200 and "Loa" in body and Catalog(body).products == expected_catalog[:12])
        for page in range(2, (len(expected_catalog) + 11) // 12 + 1):
            status, _, page_body = request({"page": str(page)})
            check("catalog page " + str(page), status == 200 and Catalog(page_body).products == expected_catalog[(page-1)*12:page*12])
        for available, label in [(0, "Hết hàng"), (9, "Sắp hết hàng"), (10, "Còn hàng")]:
            sql("UPDATE products SET stock=" + str(available) + " WHERE id=1")
            status, _, stock_catalog = request({"search_keyword": "Aura Studio"})
            check("catalog stock label at " + str(available), status == 200
                  and re.search(r'class="stock-label[^"]*">' + label, stock_catalog) is not None
                  and "sản phẩm trong kho" not in stock_catalog)
        sql("UPDATE products SET stock=20 WHERE id=1")
        status, _, detail = request({"id": "1"})
        check("detail renders seeded product", status == 200 and "Aura Studio 4" in detail)
        token_match = re.search(r'name="csrfToken" value="([^"]+)"', detail)
        if not token_match:
            raise AssertionError("CSRF form field missing")
        token = html.unescape(token_match.group(1))
        status, _, filtered = request({"brand_filter": "JBL", "category_filter": "Loa Bluetooth", "search_keyword": "Loa", "sort_order": "asc"})
        expected_ids = [int(value) for value in sql("SELECT id FROM products WHERE brand='JBL' AND category='Loa Bluetooth' AND name LIKE '%Loa%' ORDER BY FLOOR(price*(100-discount_percent)/100) ASC,id ASC").splitlines()]
        parsed_catalog = Catalog(filtered)
        actual_ids = parsed_catalog.products
        check("combined UTF-8 filters and ascending sort match database", status == 200 and actual_ids == expected_ids[:12])
        expected_filters = {"brand_filter": "JBL", "category_filter": "Loa Bluetooth", "search_keyword": "Loa", "sort_order": "asc"}
        check("sort form preserves filters", any(all(form.get(key) == value for key, value in expected_filters.items())
              for form in parsed_catalog.forms))
        attack = '\"><script>alert(1)</script>&'
        status, _, escaped = request({"search_keyword": attack})
        check("reflected HTML is escaped", status == 200 and attack not in escaped and "&lt;script&gt;" in escaped)
        status, _, _ = request({"action": "checkout", "selected_items": "1"})
        check("GET checkout rejected", status == 405)
        status, _, _ = request({"action": "remove", "id": "1"})
        check("GET remove rejected", status == 405)
        status, _, _ = request({"id": "1", "quantity": "2"}, post=True)
        check("missing CSRF rejected", status == 403)
        status, _, _ = request({"id": "1", "quantity": "2", "csrfToken": "invalid"}, post=True)
        check("invalid CSRF rejected", status == 403)
        status, _, _ = post("add", id="1", quantity="2")
        check("valid add redirects", status == 302)
        status, _, _ = post("update", id="1", quantity="4")
        check("update persists quantity in rendered cart", status == 302 and re.search(r'name="quantity_1"[^>]*value="4"', cart_body()) is not None)
        assert post("add", id="2", quantity="1")[0] == 302
        before = sales(1)
        status, headers, _ = post("checkout", selected_items=["1", "1"], quantity_1="7")
        target = urllib.parse.urljoin(base + "/products", headers.get("Location", ""))
        check("checkout review preserves cart and stock", status == 302 and target == base + "/checkout" and sales(1) == before and stock(1) == 20)
        status, headers, _ = request(path="/checkout")
        check("guest confirms after login", status == 302 and headers["Location"].endswith("/login?next=checkout"))
        check("login continues checkout", login(opener, "buyer", "CUSTOMER", "checkout").endswith("/checkout"))
        status, _, checkout = request(path="/checkout")
        check("rotated session retains selected items", status == 200 and "Aura Studio 4" in checkout)
        token = field(checkout, "csrfToken")
        confirm = dict(csrfToken=token, requestKey=field(checkout, "requestKey"),
                       recipient="Test buyer", phone="0912345678", address="Địa chỉ kiểm thử")
        status, _, _ = request(dict(confirm, phone="bad"), post=True, path="/checkout")
        check("invalid delivery preserves inventory", status == 400 and stock(1) == 20)
        sql("UPDATE products SET price=price+1000 WHERE id=1")
        status, _, price_warning = request(confirm, post=True, path="/checkout")
        check("price change requires fresh customer confirmation", status == 409 and "vừa thay đổi" in price_warning and stock(1) == 20)
        assert post("checkout", selected_items="1", quantity_1="7")[0] == 302
        refreshed_key = field(request(path="/checkout")[2], "requestKey")
        check("reselecting the same cart line obtains the updated price", refreshed_key != confirm["requestKey"])
        confirm["requestKey"] = refreshed_key
        status, headers, _ = request(confirm, post=True, path="/checkout")
        order_id = int(urllib.parse.parse_qs(urllib.parse.urlparse(headers.get("Location", "")).query)["id"][0])
        order_code = "TS-" + str(order_id)
        check("transaction commits selected quantity and stock just once", status == 302 and sales(1) == before and stock(1) == 13)
        status, _, receipt = request(dict(id=order_id), path="/orders")
        retained = cart_body()
        check("confirmation clears only purchased items", status == 200 and order_code in receipt and "Aura Studio 4" in receipt
              and 'name="quantity_1"' not in retained and 'name="quantity_2"' in retained)
        sql("UPDATE products SET price=" + str(original_price) + " WHERE id=1")
        check("order item keeps purchase price after a catalog change", int(sql("SELECT unit_price FROM order_items WHERE order_id=" + str(order_id)
              + " AND product_id=1")) == (original_price + 1000) * (100 - discount) // 100)
        assert post("remove", id="2")[0] == 302
        status, headers, _ = request(confirm, post=True, path="/checkout")
        check("replayed confirm returns same order without extra sale", status == 302 and headers["Location"].endswith("?id=" + str(order_id)) and stock(1) == 13 and sales(1) == before)
        other = browser()
        login(other, "other", "CUSTOMER", "orders")
        check("other customer cannot read buyer order", request(dict(id=order_id), path="/orders", client=other)[0] == 404)
        check("customer cannot open management orders", request(path="/admin/orders")[0] == 403)
        manager = browser()
        login(manager, "manager", "ADMIN", "admin")
        status, _, detail = request(dict(id=order_code), path="/admin/orders", client=manager)
        check("manager can search by order code", status == 200 and order_code in detail)
        status, _, missing_order = request(dict(id="TS-987654321000"), path="/admin/orders", client=manager)
        check("unmatched order code keeps manager search available", status == 404 and "Không tìm thấy đơn TS-987654321000" in missing_order and 'id="order-code"' in missing_order)
        change = dict(csrfToken=field(detail, "csrfToken"), id=order_id, status="CONFIRMED")
        check("manager confirms order", request(change, post=True, path="/admin/orders", client=manager)[0] == 302)
        check("customer observes confirmed status", "Đã xác nhận" in request(dict(id=order_id), path="/orders")[2])
        check("cannot skip shipping", request(dict(change, status="COMPLETED"), post=True, path="/admin/orders", client=manager)[0] == 409)
        for attempt in range(2):
            status, _, _ = request(dict(change, status="CANCELLED"), post=True, path="/admin/orders", client=manager)
            check("cancel restores inventory exactly once, attempt " + str(attempt + 1), status == 302 and stock(1) == 20 and sales(1) == before)

        assert post("add", id="1", quantity="1")[0] == 302
        assert post("checkout", selected_items="1", quantity_1="1")[0] == 302
        confirm["requestKey"] = field(request(path="/checkout")[2], "requestKey")
        status, headers, _ = request(confirm, post=True, path="/checkout")
        second_id = int(urllib.parse.parse_qs(urllib.parse.urlparse(headers["Location"]).query)["id"][0])
        check("a new purchase creates another order", status == 302 and second_id != order_id)
        change["id"] = second_id
        for new_status, label in (("CONFIRMED", "Đã xác nhận"), ("SHIPPING", "Đang giao"), ("COMPLETED", "Hoàn tất")):
            status, _, _ = request(dict(change, status=new_status), post=True, path="/admin/orders", client=manager)
            check("manager and customer see " + new_status, status == 302 and label in request(dict(id=second_id), path="/orders")[2])
        status, _, _ = request(dict(change, status="CANCELLED"), post=True, path="/admin/orders", client=manager)
        check("completed order cannot be cancelled or restocked", status == 409 and stock(1) == 19)

        for product_id in (2, 3):
            status, _, _ = post("add", id=str(product_id), quantity="2")
            if status != 302:
                raise AssertionError("Cannot arrange transaction fixtures")
        before_first = sales(2)
        sql("UPDATE products SET sales_count=2147483647 WHERE id=3")
        sql("CREATE TRIGGER refinement_checkout_failure BEFORE UPDATE ON products FOR EACH ROW SET NEW.stock=IF(NEW.id=3,NULL,NEW.stock)")
        status, _, _ = post("checkout", selected_items=["2", "3"], quantity_2="4", quantity_3="5")
        assert status == 302
        confirm["requestKey"] = field(request(path="/checkout")[2], "requestKey")
        status, _, error = request(confirm, post=True, path="/checkout")
        sql("DROP TRIGGER refinement_checkout_failure")
        check("second item failure rolls back order and inventory", status == 503 and sales(2) == before_first and sales(3) == 2147483647 and stock(2) == 20 and stock(3) == 20
              and sql("SELECT COUNT(*) FROM orders WHERE request_key='" + confirm["requestKey"] + "'") == "0")
        retained = cart_body()
        check("failed transaction preserves reviewed quantities in persisted cart", all(re.search(r'name="quantity_' + str(i) + r'"[^>]*value="' + str(q) + r'"', retained) is not None for i, q in [(2,4),(3,5)]))
        check("503 response hides DB details", "jdbc:" not in error.lower() and "SQLException" not in error and "13316" not in error and "root" not in error.lower())
        sql("UPDATE products SET stock=0 WHERE id=3")
        status, _, _ = request(confirm, post=True, path="/checkout")
        check("insufficient stock keeps cart and rolls back earlier products", status == 409 and sales(2) == before_first and stock(2) == 20)
        status, headers, _ = post("checkout", selected_items="3", quantity_3="2")
        check("cart reports stock drop before delivery form", status == 302 and "action=cart" in headers["Location"] and "hiện còn 0" in cart_body())

        stored = '<img src=x onerror=alert(1)>'
        image_attack = 'javascript:alert(1)'
        sql("UPDATE products SET name=CONVERT(0x" + stored.encode().hex() + " USING utf8mb4),image_url=CONVERT(0x" + image_attack.encode().hex() + " USING utf8mb4) WHERE id=4")
        status, _, stored_detail = request({"id": "4"})
        def safe_image(body):
            return image_attack not in body and re.search(r'src="(?:[^"]*/)?images/(?:product-4[^"]*|placeholder\.svg)"', body)
        check("stored HTML and unsafe image URL escaped in detail", status == 200 and stored not in stored_detail and html.escape(stored) in stored_detail and safe_image(stored_detail))
        status, _, stored_list = request({"search_keyword": stored})
        check("stored HTML and unsafe image URL escaped in catalog", status == 200 and stored not in stored_list and html.escape(stored) in stored_list and safe_image(stored_list))
        status, _, _ = post("add", id="4", quantity="1")
        stored_cart = cart_body()
        check("stored HTML and unsafe image URL escaped in cart", status == 302 and stored not in stored_cart and html.escape(stored) in stored_cart and safe_image(stored_cart))
        status, _, _ = post("remove", id="4")
        check("POST remove affects only requested item", status == 302 and 'name="quantity_4"' not in cart_body() and 'name="quantity_2"' in cart_body())
        for path in ("/product_list.jsp", "/product_detail.jsp", "/cart.jsp"):
            status, headers, _ = request(path=path)
            check("direct view redirects: " + path, status == 302 and "/products" in headers.get("Location", ""))
        status, _, _ = request({"id": "999999"})
        check("unknown product returns 404", status == 404)
        status, _, _ = request({"id": "abc"})
        check("invalid product ID returns 400", status == 400)
        print("RESULT: " + str(passed) + " PASS, 0 FAIL (HTTP + real disposable MariaDB)")
    finally:
        sql("DROP TRIGGER IF EXISTS refinement_checkout_failure")
        sql("UPDATE products SET price=" + str(original_price) + " WHERE id=1")
        for row in original_sales.splitlines():
            product_id, count, available = row.split("\t")
            sql("UPDATE products SET sales_count=" + count + ",stock=" + available + " WHERE id=" + product_id)
        for email in accounts:
            owner = "SELECT id FROM accounts WHERE email='" + email + "'"
            sql("DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE customer_id IN (" + owner + "))")
            sql("DELETE FROM orders WHERE customer_id IN (" + owner + ")")
            sql("DELETE FROM accounts WHERE email='" + email + "'")
        sql("UPDATE products SET name=CONVERT(0x" + original_text[0] + " USING utf8mb4),image_url=CONVERT(0x" + original_text[1] + " USING utf8mb4) WHERE id=4")
        print("RESTORED disposable database fixtures")


if __name__ == "__main__":
    main()
