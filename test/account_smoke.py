"""Kiểm tra đăng nhập, session và phân quyền trên instance local đã nạp seed."""
import argparse
import http.cookiejar
from html.parser import HTMLParser
from urllib.error import HTTPError
from urllib.parse import urlencode, urlsplit
from urllib.request import build_opener, HTTPCookieProcessor, HTTPRedirectHandler, Request


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


class FormToken(HTMLParser):
    def __init__(self):
        super().__init__()
        self.value = None

    def handle_starttag(self, tag, attributes):
        fields = dict(attributes)
        if tag == "input" and fields.get("name") == "csrfToken":
            self.value = fields.get("value")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("url", help="Ví dụ http://127.0.0.1:18081/Webbanloa")
    parser.add_argument("--auth-only", action="store_true", help="Bỏ hai kiểm tra render module đơn/quản lý khi test auth độc lập.")
    parser.add_argument("--local-disabled", action="store_true", help="Kiểm tra login khi SHOP_LOCAL_ACCOUNTS tắt.")
    args = parser.parse_args()
    base = args.url.rstrip("/")
    if urlsplit(base).hostname not in {"127.0.0.1", "localhost", "::1"}:
        parser.error("Chỉ chạy trên loopback.")
    jar = http.cookiejar.CookieJar()
    client = build_opener(NoRedirect, HTTPCookieProcessor(jar))

    def request(path, data=None):
        body = None if data is None else urlencode(data).encode()
        req = Request(base + path, data=body)
        try:
            result = client.open(req, timeout=15)
        except HTTPError as error:
            result = error
        with result:
            return result.status, result.headers.get("Location", ""), result.read().decode("utf-8")

    def token(path):
        status, _, page = request(path)
        assert status == 200, (path, status)
        fields = FormToken()
        fields.feed(page)
        assert fields.value, path
        return fields.value

    def sid():
        return next(cookie.value for cookie in jar if cookie.name == "JSESSIONID")

    def check(label, expression):
        assert expression, label
        print("PASS", label)

    if args.local_disabled:
        status, _, page = request("/login")
        check("regular login available", status == 200 and 'name="email"' in page)
        check("no local picker", 'name="localProfile"' not in page)
        fields = {"csrfToken": token("/login")}
        check("local picker disabled", request("/login", dict(fields, localProfile="admin"))[0] == 403)
        status, _, _ = request("/login", dict(fields, email="quanly@example.test", password="Tuna-QuanLy-01!"))
        check("local password account disabled", status == 401)
        return

    status, location, _ = request("/admin/orders")
    check("guest management gate", status == 302 and "/login?next=admin" in location)
    status, location, _ = request("/admin")
    check("guest management home gate", status == 302 and "/login?next=admin" in location)
    status, location, _ = request("/orders")
    check("guest order gate", status == 302 and "/login?next=orders" in location)
    before = token("/products?id=1")
    status, _, _ = request("/products", {"action": "add", "id": 1, "quantity": 2, "csrfToken": before})
    check("guest cart populated", status == 302)
    before_login = sid()
    customer = {"email": "khach@example.test", "password": "Tuna-Khach-01!", "next": "orders"}
    check("login requires token", request("/login", customer)[0] == 403)
    status, _, page = request("/login", dict(customer, password="incorrect", csrfToken=before))
    check("invalid login has feedback", status == 401 and 'role="alert"' in page)
    status, location, _ = request("/login", dict(customer, csrfToken=before))
    check("customer destination", status == 302 and location.endswith("/orders"))
    check("session rotated", before_login != sid())
    if not args.auth_only:
        check("customer can read own orders page", request("/orders")[0] == 200)
    status, _, cart = request("/products?action=cart")
    check("cart survived login", status == 200 and 'name="quantity_1"' in cart)
    check("customer management gate", request("/admin/orders")[0] == 403)
    check("logout requires fresh token", request("/logout", {"csrfToken": before})[0] == 403)
    check("logout requires POST", request("/logout")[0] == 405)
    status, location, _ = request("/logout", {"csrfToken": token("/products")})
    check("customer logout", status == 302 and location.endswith("/products"))
    check("after logout order gate", request("/orders")[0] == 302)
    check("after logout cart empty", 'name="quantity_1"' not in request("/products?action=cart")[2])
    status, location, _ = request("/login", {
        "email": "quanly@example.test", "password": "Tuna-QuanLy-01!",
        "next": "orders", "csrfToken": token("/login"),
    })
    check("admin lands on management", status == 302 and location.endswith("/admin"))
    if not args.auth_only:
        check("admin can read management", request("/admin")[0] == 200)
    check("admin cannot checkout", request("/checkout")[0] == 403)
    check("admin logout", request("/logout", {"csrfToken": token("/products")})[0] == 302)
    check("local picker visible", 'name="localProfile"' in request("/login")[2])
    for profile, destination in [("customer", "/checkout"), ("admin", "/admin")]:
        status, location, _ = request("/login", {"localProfile": profile, "next": "checkout", "csrfToken": token("/login")})
        check("local picker " + profile, status == 302 and location.endswith(destination))
        check("picker logout " + profile, request("/logout", {"csrfToken": token("/products")})[0] == 302)


if __name__ == "__main__":
    main()
