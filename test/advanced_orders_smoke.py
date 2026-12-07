"""Exercise order tracking, filters, reorder and cancellation in a disposable shop."""
import argparse
import base64
import hashlib
import http.cookiejar
import re
import secrets
import subprocess
from urllib.error import HTTPError
from urllib.parse import urlencode, urlsplit
from urllib.request import build_opener, HTTPCookieProcessor, Request
from account_smoke import NoRedirect, FormToken


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for key in ("url", "database", "mysql-bin"):
        parser.add_argument("--" + key, required=True)
    args = parser.parse_args()
    if urlsplit(args.url).hostname != "127.0.0.1" or not re.fullmatch(
            r"webloa_(?:redesign_verify|orders_[a-f0-9]{10})", args.database):
        parser.error("A disposable loopback shop and verification database are required.")
    mysql = [args.mysql_bin, "--no-defaults", "--protocol=TCP", "--host=127.0.0.1", "--port=13316",
             "--user=root", "--default-character-set=utf8mb4", "--batch", "--skip-column-names", args.database]
    def sql(query):
        return subprocess.run(mysql, input=query, text=True, encoding="utf8", capture_output=True, check=True).stdout.strip()

    def request(client, route, fields=None):
        data = None if fields is None else urlencode(fields).encode()
        try:
            result = client.open(Request(args.url.rstrip("/") + route, data=data), timeout=15)
        except HTTPError as error:
            result = error
        with result:
            return result.status, result.headers.get("Location", ""), result.read().decode()

    def token(body):
        form = FormToken()
        form.feed(body)
        assert form.value
        return form.value

    marker = "order_" + secrets.token_hex(6)
    password = secrets.token_hex(16)
    salt = secrets.token_bytes(16)
    hashed = "100000:" + base64.b64encode(salt).decode() + ":" + base64.b64encode(
        hashlib.pbkdf2_hmac("sha256", password.encode(), salt, 100000)).decode()
    people = []
    goods = []
    def login(suffix, role):
        username = marker + suffix
        identifier = int(sql("INSERT INTO accounts(username,email,display_name,role,password_hash) "
                  + f"VALUES('{username}','{username}@example.test','{username}','{role}','{hashed}'); SELECT LAST_INSERT_ID();"))
        people.append(identifier)
        client = build_opener(NoRedirect, HTTPCookieProcessor(http.cookiejar.CookieJar()))
        csrf = token(request(client, "/login")[2])
        assert request(client, "/login", dict(username=username, password=password, csrfToken=csrf))[0] == 302
        return identifier, client, token(request(client, "/products")[2])

    def product(suffix):
        item = int(sql("INSERT INTO products(name,brand,category,price,power,image_url,stock,sales_count) "
                       + f"VALUES('{marker}{suffix}','Fixture','Loa Bluetooth',80000,'','images/product-1.webp',10,0); SELECT LAST_INSERT_ID();"))
        goods.append(item)
        return item

    checks = 0
    def check(label, condition):
        nonlocal checks
        if not condition: raise AssertionError(label)
        checks += 1
        print("PASS " + label)

    try:
        buyer, customer, csrf = login("buyer", "CUSTOMER")
        _, stranger, stranger_csrf = login("other", "CUSTOMER")
        manager, admin, admin_csrf = login("manager", "ADMIN")
        first, second = product("A"), product("B")
        sql(f"INSERT INTO customer_profiles VALUES({buyer},'Profile recipient','0900000001','Profile address')")
        for item in goods:
            assert request(customer, "/products", dict(action="add", id=item, quantity=2, csrfToken=csrf))[0] == 302
        # The fixture client submits the same form encoding used by the actual cart.
        form = [("action", "checkout"), ("csrfToken", csrf)]
        for item in goods:
            form.extend([("selected_items", item), ("quantity_" + str(item), "2")])
        assert request(customer, "/products", form)[0] == 302
        status, _, review = request(customer, "/checkout")
        check("checkout uses saved recipient, phone and address", status == 200 and "Profile recipient" in review
              and "Profile address" in review and "0900000001" in review)
        key = re.search(r'name="requestKey" value="([^"]+)"', review).group(1)
        sql(f"UPDATE customer_cart SET quantity=1 WHERE customer_id={buyer} AND product_id={first}")
        rejected = request(customer, "/checkout", dict(csrfToken=csrf,requestKey=key,recipient="Buyer",phone="0900000001",address="Street"))
        check("confirmation rejects a cart reduced in another session",
              rejected[0] == 409 and sql(f"SELECT stock FROM products WHERE id={first}") == "10"
              and sql(f"SELECT COUNT(*) FROM orders WHERE request_key='{key}'") == "0")
        sql(f"UPDATE customer_cart SET quantity=2 WHERE customer_id={buyer} AND product_id={first}")
        status, link, _ = request(customer, "/checkout", dict(csrfToken=csrf, requestKey=key, recipient="Buyer",
                                 phone="0900000001", address="Street"))
        order = int(link.split("?id=")[1])
        route = "/orders?id=" + str(order)
        body = request(customer, route)[2]
        check("post-confirmation notice and creation timeline", status == 302 and "Đặt hàng thành công" in body
              and "Lịch sử đơn hàng" in body and marker + "buyer" in body)
        check("confirmation notice consumed once", "Đặt hàng thành công" not in request(customer, route)[2])
        action = dict(action="cancel", id=order, note="Customer cancellation", csrfToken=csrf)
        check("another customer cannot cancel", request(stranger, "/orders", dict(action, csrfToken=stranger_csrf))[0] == 404)
        check("cancel requires CSRF", request(customer, "/orders", dict(action, csrfToken=""))[0] == 403)
        check("customer cancels pending order", request(customer, "/orders", action)[0] == 302 and "Customer cancellation" in request(customer, route)[2])
        check("duplicate cancel restores stock once", request(customer, "/orders", action)[0] == 302
              and sql(f"SELECT GROUP_CONCAT(stock ORDER BY id) FROM products WHERE id IN ({first},{second})") == "10,10"
              and sql(f"SELECT COUNT(*) FROM order_events WHERE order_id={order}") == "2"
              and sql(f"SELECT COUNT(*) FROM inventory_movements WHERE product_id IN ({first},{second})") == "4")
        sql(f"UPDATE products SET stock=1,price=90000 WHERE id={first}; UPDATE products SET active=FALSE WHERE id={second}")
        check("reorder uses available quantity and skips inactive product",
              request(customer, "/orders", dict(action="reorder", id=order, csrfToken=csrf))[0] == 302 and
              sql(f"SELECT CONCAT(product_id,':',quantity) FROM customer_cart WHERE customer_id={buyer}") == f"{first}:1")
        check("reorder reports nothing available", request(customer, "/orders", dict(action="reorder", id=order, csrfToken=csrf))[0] == 409)
        check("another customer cannot reorder", request(stranger, "/orders", dict(action="reorder", id=order, csrfToken=stranger_csrf))[0] == 404)
        # Isolated historical rows exercise date boundaries & pagination without placing further purchases.
        for n in range(14):
            sql("INSERT INTO orders(customer_id,request_key,recipient,phone,address,status,created_at) "
                + f"VALUES({buyer},UUID(),'History{n}','0901234567','Street','PENDING','2024-02-29 23:59:59')")
        filt = "/admin/orders?status=PENDING&from=2024-02-29&to=2024-02-29&phone=901234567"
        first_page, second_page = request(admin, filt)[2], request(admin, filt + "&page=2")[2]
        check("status date phone filters are combined and paginated in SQL", first_page.count('class="order-list-row"') == 12
              and second_page.count('class="order-list-row"') == 2 and "Trang sau" in first_page and "Trang trước" in second_page)
        for mismatch in (filt.replace("PENDING", "COMPLETED"), filt.replace("&from=2024-02-29", "&from=2024-03-01").replace("&to=2024-02-29", "&to=2024-03-02"),
                         filt.replace("901234567", "111111111")):
            check("non-matching combined filter yields empty page", 'class="order-list-row"' not in request(admin, mismatch)[2])
        latest = int(sql(f"SELECT MAX(id) FROM orders WHERE customer_id={buyer}"))
        note = "Ready at counter"
        check("manager updates with note", request(admin, "/admin/orders", dict(id=latest, status="CONFIRMED", csrfToken=admin_csrf, note=note))[0] == 302)
        check("confirmed order cannot be cancelled by customer", request(customer, "/orders", dict(action, id=latest))[0] == 409)
        check("timeline records staff identity and note", sql(f"SELECT CONCAT(actor_id,':',actor_role,':',note) FROM order_events WHERE order_id={latest}") == f"{manager}:ADMIN:{note}"
              and note in request(customer, "/orders?id=" + str(latest))[2])
        print(f"RESULT {checks} PASS, 0 FAIL")
    finally:
        if goods:
            ids = ",".join(map(str, goods))
            sql(f"DELETE FROM inventory_movements WHERE product_id IN ({ids})")
        for account in people:
            sql(f"DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE customer_id={account}); "
                + f"DELETE FROM orders WHERE customer_id={account}; DELETE FROM accounts WHERE id={account}")
        if goods: sql(f"DELETE FROM products WHERE id IN ({ids})")


if __name__ == "__main__":
    main()
