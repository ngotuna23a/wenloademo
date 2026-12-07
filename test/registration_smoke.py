"""Registration and username login checks against a disposable local database."""
import argparse
import http.cookiejar
import secrets
import subprocess
from urllib.request import build_opener, HTTPCookieProcessor, Request
from urllib.parse import urlencode, urlsplit
from urllib.error import HTTPError
from account_smoke import NoRedirect, FormToken


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--url", required=True)
    parser.add_argument("--database", required=True)
    parser.add_argument("--mysql-bin", required=True)
    args = parser.parse_args()
    if urlsplit(args.url).hostname != "127.0.0.1" or args.database != "webloa_redesign_verify":
        parser.error("Use the disposable loopback shop and webloa_redesign_verify database.")
    username = "reg_" + secrets.token_hex(8)
    mysql = [args.mysql_bin, "--no-defaults", "--protocol=TCP", "--host=127.0.0.1", "--port=13316",
             "--user=root", "--batch", "--skip-column-names", args.database]
    client = build_opener(NoRedirect, HTTPCookieProcessor(http.cookiejar.CookieJar()))

    def request(route, fields=None):
        data = None if fields is None else urlencode(fields).encode()
        try:
            result = client.open(Request(args.url + route, data=data), timeout=15)
        except HTTPError as error:
            result = error
        with result:
            return result.status, result.headers, result.read().decode()

    def token(route):
        status, _, page = request(route)
        assert status == 200
        form = FormToken()
        form.feed(page)
        assert form.value
        return form.value

    fields = dict(username=username, email=username + "@example.test", displayName="Registration Test",
                  password="Registration123!", confirmPassword="Registration123!", next="checkout", role="ADMIN")
    try:
        assert request("/register", fields)[0] == 403
        fields["csrfToken"] = token("/register")
        for change in [dict(username="a!"), dict(email="bad-email"), dict(password="short"),
                       dict(confirmPassword="different"), dict(displayName="")]:
            assert request("/register", dict(fields, **change))[0] == 400
        status, headers, _ = request("/register", fields)
        assert status == 302 and "/login" in headers["Location"] and "next=checkout" in headers["Location"]
        assert request("/register", fields)[0] == 409
        assert request("/register", dict(fields, username=username + "_2"))[0] == 409
        result = subprocess.run(mysql, input=f"SELECT role,local_only,password_hash FROM accounts WHERE username='{username}'",
                                text=True, capture_output=True, check=True).stdout.strip().split("\t")
        assert result[:2] == ["CUSTOMER", "0"] and result[2].startswith("600000:")
        assert fields["password"] not in result[2]
        status, headers, _ = request("/login", dict(username=username.upper(), password=fields["password"],
                                                  csrfToken=token("/login"), next="orders"))
        assert status == 302 and headers["Location"].endswith("/orders")
        assert request("/admin")[0] == 403
        assert request("/orders")[0] == 200
        assert request("/logout", {"csrfToken": token("/products")})[0] == 302
        assert request("/orders")[0] == 302
        print("PASS registration validation, CSRF, uniqueness, password hash, customer-only role, username login and logout")
    finally:
        subprocess.run(mysql, input=f"DELETE FROM accounts WHERE username='{username}' AND email='{fields['email']}'",
                       text=True, capture_output=True, check=True)


if __name__ == "__main__":
    main()
