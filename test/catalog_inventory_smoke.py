"""Create a catalog product using uploaded media on a disposable local shop."""
import argparse
import http.cookiejar
import json
import re
import secrets
import subprocess
from pathlib import Path
from urllib.request import build_opener, HTTPCookieProcessor, Request
from urllib.parse import urlencode, urlsplit, parse_qs
from urllib.error import HTTPError
from account_smoke import NoRedirect, FormToken
from http_smoke import Catalog

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--mysql-bin", required=True)
    args = parser.parse_args()
    base = "http://127.0.0.1:18081/Webbanloa"
    name = "CatalogFixture" + secrets.token_hex(5)
    client = build_opener(NoRedirect, HTTPCookieProcessor(http.cookiejar.CookieJar()))
    guest = build_opener(NoRedirect, HTTPCookieProcessor(http.cookiejar.CookieJar()))
    product = None
    def request(route, fields=None, browser=None, raw=None, mime=None):
        body = raw if raw is not None else None if fields is None else urlencode(fields).encode()
        req = Request(base + route, data=body)
        if mime: req.add_header("Content-Type", mime)
        try: result = (browser or client).open(req, timeout=15)
        except HTTPError as error: result = error
        with result: return result.status, result.headers, result.read()
    def token(page):
        form = FormToken()
        form.feed(page.decode())
        assert form.value
        return form.value
    def sql(query):
        return subprocess.run([args.mysql_bin,"--no-defaults","--protocol=TCP","--host=127.0.0.1",
                               "--port=13316","--user=root","--batch","--skip-column-names",
                               "webloa_redesign_verify"],input=query,capture_output=True,text=True,check=True).stdout.strip()
    def upload(data, csrf, browser=None):
        boundary = "fixture" + secrets.token_hex(8)
        body = (f"--{boundary}\r\nContent-Disposition: form-data; name=\"csrfToken\"\r\n\r\n{csrf}\r\n"
                f"--{boundary}\r\nContent-Disposition: form-data; name=\"image\"; filename=\"../../test.jpg\"\r\n"
                "Content-Type: image/jpeg\r\n\r\n").encode()+data+f"\r\n--{boundary}--\r\n".encode()
        return request("/admin/upload",raw=body,mime="multipart/form-data; boundary="+boundary,browser=browser)
    try:
        assert request("/admin/products?action=new",browser=guest)[0] == 302
        page = request("/login")[2]
        assert request("/login",dict(username="managerdemo",password="manager123",csrfToken=token(page)))[0] == 302
        status, _, page = request("/admin/products?action=new")
        assert status == 200
        csrf = token(page)
        assert upload(b"<svg/>",csrf)[0] == 415
        assert upload(b"not an image",csrf)[0] == 415
        photo = Path("web/images/anh1.jpg").read_bytes()
        assert upload(photo,"wrong")[0] == 403
        assert upload(photo,csrf,guest)[0] == 302
        assert upload(b"x"*(5*1024*1024+1),csrf)[0] == 413
        status, _, data = upload(photo,csrf)
        assert status == 201
        path = json.loads(data)["path"]
        assert re.fullmatch(r"media\?name=[0-9a-f-]{36}\.jpg",path), path
        status, headers, data = request("/"+path,browser=guest)
        assert status == 200 and headers.get_content_type()=="image/jpeg" and data==photo
        for source, suffix in [("docs/screenshots/login-mobile.png", ".png"), ("web/images/product-1.webp", ".webp")]:
            status, _, data = upload(Path(source).read_bytes(), csrf)
            assert status == 201
            uploaded = json.loads(data)["path"]
            assert uploaded.endswith(suffix) and request("/"+uploaded,browser=guest)[0] == 200
        assert request("/media?name=../../README.md",browser=guest)[0] == 404
        fields = dict(id=0,version=0,originalStock=0,name=name,brand=name,category=name,
                      price=123456,stock=3,active=1,description="Fixture description",
                      specs="Connection: Bluetooth",gallery=path,reason="Initial fixture stock",csrfToken=csrf)
        assert request("/admin/products",dict(fields,reason=""))[0] == 400
        status, headers, _ = request("/admin/products",fields)
        assert status == 302
        product = int(parse_qs(urlsplit(headers["Location"]).query)["id"][0])
        detail = request("/products?id="+str(product),browser=guest)[2].decode()
        assert all(text in detail for text in [name,path,"Bluetooth","Fixture description"])
        catalog = request("/products?"+urlencode(dict(brand_filter=name,category_filter=name,
                            min_price=123456,max_price=123456,in_stock=1,sort_order="newest")),browser=guest)[2].decode()
        assert Catalog(catalog).products == [product]
        assert '<option value="'+name+'"' in catalog
        assert Catalog(request("/products?"+urlencode(dict(brand_filter=name,min_price=123457)),browser=guest)[2].decode()).products == []
        assert request("/products?min_price=100&max_price=1",browser=guest)[0] == 400
        assert name in request("/admin/products?stock=low&state=active")[2].decode()
        assert sql(f"SELECT delta FROM inventory_movements WHERE product_id={product}") == "3"
        print("PASS upload permissions, CSRF, limits, durable media, product create, dynamic facets, price/stock filters and stock audit")
    finally:
        # Identify only this run's fixture if a request timed out after commit.
        if product is None:
            result = sql(f"SELECT id FROM products WHERE name='{name}'")
            if result: product = int(result)
        if product is not None:
            sql(f"DELETE FROM inventory_movements WHERE product_id={product}; DELETE FROM product_content WHERE product_id={product}; DELETE FROM products WHERE id={product} AND name='{name}'")

if __name__ == "__main__": main()
