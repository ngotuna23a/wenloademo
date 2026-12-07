"""Check inventory editing on a disposable loopback shop, using one temporary product."""
import argparse
import http.cookiejar
import re
import secrets
import subprocess
from urllib.error import HTTPError
from urllib.parse import urlencode, urlsplit
from urllib.request import build_opener, HTTPCookieProcessor, Request

from account_smoke import FormToken, NoRedirect
from http_smoke import Catalog


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--url", required=True)
    parser.add_argument("--disposable-db", required=True)
    parser.add_argument("--mysql-bin", required=True)
    args = parser.parse_args()
    url = urlsplit(args.url)
    if (url.scheme != "http" or url.hostname != "127.0.0.1" or url.port is None
            or not re.fullmatch(r"[a-zA-Z0-9_]+", args.disposable_db) or args.disposable_db == "webloa"):
        parser.error("Use an explicit loopback URL and a disposable database.")
    base = args.url.rstrip("/")
    mysql = [args.mysql_bin, "--no-defaults", "--protocol=TCP", "--host=127.0.0.1", "--port=13316",
             "--user=root", "--batch", "--skip-column-names", args.disposable_db]

    def sql(query):
        return subprocess.run(mysql, input=query, capture_output=True, text=True, check=True).stdout.strip()

    def request(client, route, fields=None):
        data = None if fields is None else urlencode(fields).encode()
        try:
            result = client.open(Request(base + route, data=data), timeout=10)
        except HTTPError as error:
            result = error
        with result:
            return result.status, result.read().decode()

    def token(page):
        form = FormToken()
        form.feed(page)
        assert form.value
        return form.value

    admin = build_opener(NoRedirect, HTTPCookieProcessor(http.cookiejar.CookieJar()))
    guest = build_opener(NoRedirect, HTTPCookieProcessor(http.cookiejar.CookieJar()))
    name = "InventoryFixture" + secrets.token_hex(6)
    product = int(sql("INSERT INTO products(name,brand,category,price,power,image_url) VALUES "
                      f"('{name}','Test','Test',120000,'N/A','images/product-1.webp'); SELECT LAST_INSERT_ID();"))
    detail = f"/products?id={product}"
    edit = f"/admin/products?id={product}"
    try:
        assert request(guest, edit)[0] == 302
        status, page = request(guest, detail)
        assert status == 200 and name in page, "wrong app or database"
        _, page = request(admin, "/login")
        assert request(admin, "/login", {"csrfToken": token(page), "username": "managerdemo",
                                        "password": "manager123"})[0] == 302
        status, page = request(admin, edit)
        assert status == 200
        fields = dict(id=product, version=0, originalStock=20, name=name, price=130000, stock=7,
                      brand="Test", category="Test", reason="Inventory smoke adjustment", active=1, description="Updated description", specs="Color: Blue", gallery="images/product-2.webp")
        assert request(admin, "/admin/products", fields)[0] == 403
        fields["csrfToken"] = token(page)
        assert request(admin, "/admin/products", dict(fields, price=0))[0] == 400
        assert request(admin, "/admin/products", dict(fields, gallery="images/missing.webp"))[0] == 400
        assert request(admin, "/admin/products", fields)[0] == 302
        status, page = request(guest, detail)
        assert status == 200 and all(value in page for value in ["Updated description", "Blue", "images/product-2.webp"])
        assert sql(f"SELECT CONCAT(price,':',stock) FROM products WHERE id={product}") == "130000:7"
        status, invalid_page = request(admin, "/admin/products", dict(fields, price=0))
        assert status == 400
        assert 'name="version" value="0"' in invalid_page
        assert 'name="originalStock" value="20"' in invalid_page
        assert request(admin, "/admin/products", fields)[0] == 409, "stale editor overwrote newer values"
        fields.update(version=1, originalStock=7)
        for field in ["description", "specs", "gallery"]:
            assert request(admin, "/admin/products", dict(fields, **{field: ""}))[0] == 400
        fields.pop("active")
        assert request(admin, "/admin/products", fields)[0] == 302
        assert request(guest, detail)[0] == 404
        assert product not in Catalog(request(guest, "/products?search_keyword=" + name)[1]).products
        assert name in request(admin, "/admin")[1]
        print("PASS inventory permissions, CSRF, validation, price, stock, media, stale edits and visibility")
    finally:
        sql(f"DELETE FROM inventory_movements WHERE product_id={product}; DELETE FROM product_content WHERE product_id={product}; DELETE FROM products WHERE id={product} AND name='{name}'")


if __name__ == "__main__":
    main()
