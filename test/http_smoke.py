"""HTTP + MariaDB regression checks. Mutates/restores a disposable localhost DB only."""

import argparse
import html
import http.cookiejar
import re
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
        self.in_title = False
        self.feed(document)

    def handle_starttag(self, tag, attributes):
        attrs = dict(attributes)
        if tag == "article":
            self.in_product = "product-item" in attrs.get("class", "").split()
        elif tag == "h3" and self.in_product:
            self.in_title = True
        elif tag == "a" and self.in_title:
            product_id = urllib.parse.parse_qs(urllib.parse.urlparse(attrs.get("href", "")).query).get("id")
            if product_id:
                self.products.append(int(product_id[0]))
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

    opener = urllib.request.build_opener(
        urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()), NoRedirect())
    base = args.url.rstrip("/")

    def request(params=None, post=False, path="/products"):
        encoded = urllib.parse.urlencode(params or {}, doseq=True)
        url = base + path + ("?" + encoded if encoded and not post else "")
        req = urllib.request.Request(url, data=encoded.encode("utf-8") if post else None)
        try:
            response = opener.open(req, timeout=15)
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

    original_sales = sql("SELECT id,sales_count FROM products WHERE id IN (1,2,3) ORDER BY id")
    original_text = sql("SELECT HEX(name),HEX(image_url) FROM products WHERE id=4").split("\t")
    if len(original_sales.splitlines()) != 3 or len(original_text) != 2:
        raise AssertionError("Expected seeded disposable fixtures are missing")
    try:
        status, _, body = request()
        expected_catalog = [int(value) for value in sql("SELECT id FROM products ORDER BY price DESC,id ASC").splitlines()]
        check("catalog responds with UTF-8 seeded content", status == 200 and "Loa" in body and Catalog(body).products == expected_catalog)
        status, _, detail = request({"id": "1"})
        check("detail renders seeded product", status == 200 and "Aura Studio 4" in detail)
        token_match = re.search(r'name="csrfToken" value="([^"]+)"', detail)
        if not token_match:
            raise AssertionError("CSRF form field missing")
        token = html.unescape(token_match.group(1))
        status, _, filtered = request({"brand_filter": "JBL", "category_filter": "Loa Bluetooth", "search_keyword": "Loa", "sort_order": "asc"})
        expected_ids = [int(value) for value in sql("SELECT id FROM products WHERE brand='JBL' AND category='Loa Bluetooth' AND name LIKE '%Loa%' ORDER BY price ASC,id ASC").splitlines()]
        parsed_catalog = Catalog(filtered)
        actual_ids = parsed_catalog.products
        check("combined UTF-8 filters and ascending sort match database", status == 200 and actual_ids == expected_ids)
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
        before = sales(1)
        status, _, _ = post("checkout", selected_items=["1", "1"], quantity_1="7")
        check("real checkout commits submitted quantity once with duplicate IDs", status == 302 and sales(1) == before + 7)
        checkout_body = cart_body()
        check("checkout removes cart item and shows server flash", 'name="quantity_1"' not in checkout_body and "Mua hàng thành công" in checkout_body)
        status, _, _ = post("checkout", selected_items="1", quantity_1="7")
        check("checkout replay rejected without extra sale", status == 400 and sales(1) == before + 7)

        for product_id in (2, 3):
            status, _, _ = post("add", id=str(product_id), quantity="2")
            if status != 302:
                raise AssertionError("Cannot arrange transaction fixtures")
        before_first = sales(2)
        sql("UPDATE products SET sales_count=2147483647 WHERE id=3")
        status, _, error = post("checkout", selected_items=["2", "3"], quantity_2="4", quantity_3="5")
        check("second item overflow returns 503 and rolls back first real update", status == 503 and sales(2) == before_first and sales(3) == 2147483647)
        retained = cart_body()
        check("failed transaction preserves both server cart quantities", all(re.search(r'name="quantity_' + str(i) + r'"[^>]*value="2"', retained) is not None for i in (2, 3)))
        check("503 response hides DB details", "jdbc:" not in error.lower() and "SQLException" not in error and "13316" not in error and "root" not in error.lower())

        stored = '<img src=x onerror=alert(1)>'
        image_attack = 'javascript:alert(1)'
        sql("UPDATE products SET name=CONVERT(0x" + stored.encode().hex() + " USING utf8mb4),image_url=CONVERT(0x" + image_attack.encode().hex() + " USING utf8mb4) WHERE id=4")
        status, _, stored_detail = request({"id": "4"})
        check("stored HTML and unsafe image URL escaped in detail", status == 200 and stored not in stored_detail and html.escape(stored) in stored_detail and 'src="images/placeholder.svg"' in stored_detail)
        status, _, stored_list = request()
        check("stored HTML and unsafe image URL escaped in catalog", status == 200 and stored not in stored_list and html.escape(stored) in stored_list and 'src="images/placeholder.svg"' in stored_list)
        status, _, _ = post("add", id="4", quantity="1")
        stored_cart = cart_body()
        check("stored HTML and unsafe image URL escaped in cart", status == 302 and stored not in stored_cart and html.escape(stored) in stored_cart and 'src="images/placeholder.svg"' in stored_cart)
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
        for row in original_sales.splitlines():
            product_id, count = row.split("\t")
            sql("UPDATE products SET sales_count=" + count + " WHERE id=" + product_id)
        sql("UPDATE products SET name=CONVERT(0x" + original_text[0] + " USING utf8mb4),image_url=CONVERT(0x" + original_text[1] + " USING utf8mb4) WHERE id=4")
        print("RESTORED disposable database fixtures")


if __name__ == "__main__":
    main()
