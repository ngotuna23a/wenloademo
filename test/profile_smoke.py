"""Profile editing, password rotation and customer cart persistence on a disposable local shop."""
import argparse
from http.cookiejar import CookieJar
from html.parser import HTMLParser
import secrets
import subprocess
from urllib.error import HTTPError
from urllib.parse import urlencode, urlsplit
from urllib.request import build_opener, HTTPCookieProcessor, Request

from account_smoke import FormToken, NoRedirect


class Inputs(HTMLParser):
    def __init__(self):
        super().__init__()
        self.values = {}

    def handle_starttag(self, tag, attrs):
        fields = dict(attrs)
        if tag == "input":
            self.values[fields.get("name")] = fields.get("value", "")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--url", required=True)
    parser.add_argument("--database", required=True)
    parser.add_argument("--mysql-bin", required=True)
    args = parser.parse_args()
    if urlsplit(args.url).hostname != "127.0.0.1" or args.database != "webloa_redesign_verify":
        parser.error("Use the loopback verification instance and webloa_redesign_verify.")
    base = args.url.rstrip("/")
    mysql = [args.mysql_bin, "--no-defaults", "--protocol=TCP", "--host=127.0.0.1", "--port=13316",
             "--user=root", "--batch", "--skip-column-names", args.database]
    username = "profile_" + secrets.token_hex(6)
    email = username + "@example.test"
    password, replacement = secrets.token_urlsafe(14), secrets.token_urlsafe(14)
    client = build_opener(NoRedirect, HTTPCookieProcessor(CookieJar()))

    def request(route, data=None):
        encoded = None if data is None else urlencode(data).encode()
        try:
            result = client.open(Request(base + route, data=encoded), timeout=15)
        except HTTPError as error:
            result = error
        with result:
            return result.status, result.headers, result.read().decode()

    def token(route):
        status, _, page = request(route)
        assert status == 200, (route, status)
        form = FormToken()
        form.feed(page)
        assert form.value
        return form.value

    def quantity():
        status, _, page = request("/products?action=cart")
        assert status == 200
        fields = Inputs()
        fields.feed(page)
        return int(fields.values.get("quantity_1", 0))

    def login(secret):
        return request("/login", dict(username=username, password=secret, csrfToken=token("/login"), next="profile"))[0]

    def logout():
        assert request("/logout", dict(csrfToken=token("/profile")))[0] == 302

    try:
        assert request("/profile")[1]["Location"].endswith("/login?next=profile")
        status, _, _ = request("/register", dict(username=username, email=email, displayName="Test User",
                           password=password, confirmPassword=password, csrfToken=token("/register")))
        assert status == 302
        assert request("/products", dict(action="add", id=1, quantity=2, csrfToken=token("/products?id=1")))[0] == 302
        assert login(password) == 302 and quantity() == 2
        profile = dict(action="profile", displayName="Profile Tester", recipient="Test Recipient",
                       phone="0901234567", address="123 Test Street")
        assert request("/profile", profile)[0] == 403
        profile["csrfToken"] = token("/profile")
        assert request("/profile", dict(profile, phone="invalid"))[0] == 400
        assert request("/profile", profile)[0] == 302
        status, _, page = request("/profile")
        assert status == 200 and all(text in page for text in ("Profile Tester", "Test Recipient", "123 Test Street"))
        changes = dict(action="password", currentPassword=password, newPassword=replacement,
                       confirmPassword=replacement, csrfToken=token("/profile"))
        assert request("/profile", dict(changes, currentPassword="wrong"))[0] == 400
        assert request("/profile", dict(changes, confirmPassword="mismatch"))[0] == 400
        assert request("/profile", changes)[0] == 302
        assert token("/profile") != changes["csrfToken"]
        logout()
        assert quantity() == 0 and login(password) == 401
        assert request("/products", dict(action="add", id=1, quantity=1, csrfToken=token("/products?id=1")))[0] == 302
        assert login(replacement) == 302 and quantity() == 3
        assert request("/products", dict(action="update", id=1, quantity=4, csrfToken=token("/profile")))[0] == 302
        logout()
        assert login(replacement) == 302 and quantity() == 4
        profile["csrfToken"] = token("/profile")
        assert request("/profile", dict(profile, recipient="", phone="", address=""))[0] == 302
        assert "123 Test Street" not in request("/profile")[2]
        assert request("/products", dict(action="remove", id=1, csrfToken=token("/profile")))[0] == 302
        logout()
        assert login(replacement) == 302 and quantity() == 0
        print("PASS profile access, defaults, validation, CSRF, password rotation, cart merge/update/remove across sessions")
    finally:
        sql = f"DELETE FROM accounts WHERE username='{username}' AND email='{email}'"
        subprocess.run(mysql, input=sql, capture_output=True, check=True, text=True)


if __name__ == "__main__":
    main()
