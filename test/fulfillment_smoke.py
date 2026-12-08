"""Payment, delivery and return checks against the disposable local database."""

import argparse
import base64
from concurrent.futures import ThreadPoolExecutor
import hashlib
import html
import http.cookiejar
import json
import re
import secrets
import subprocess
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path
from uuid import uuid4


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, request, fp, code, message, headers, newurl):
        return None


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--disposable-db", action="store_true", required=True)
    parser.parse_args()
    base = "http://127.0.0.1:18081/Webbanloa"
    mysql = [r"C:\xampp\mysql\bin\mysql.exe", "--no-defaults", "--protocol=TCP",
             "--host=127.0.0.1", "--port=13316", "--user=root", "--batch",
             "--skip-column-names", "--default-character-set=utf8mb4", "webloa_redesign_verify", "-e"]
    passed = 0
    owners = []
    product = None
    unpaid = None
    stock = sales = None
    bank_before = None

    def sql(query):
        result = subprocess.run(mysql + [query], capture_output=True, encoding="utf-8")
        assert result.returncode == 0, "Disposable database command failed"
        return result.stdout.strip()

    def literal(value):
        return "'" + str(value).replace("\\", "\\\\").replace("'", "''") + "'"

    def client():
        return urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()), NoRedirect())

    def request(browser, route, values=None):
        data = urllib.parse.urlencode(values, doseq=True).encode() if values is not None else None
        try:
            response = browser.open(base + route, data=data, timeout=20)
        except urllib.error.HTTPError as failure:
            response = failure
        with response:
            return response.code, response.headers, response.read().decode("utf-8")

    def field(document, name):
        found = re.search(r'name="' + re.escape(name) + r'"[^>]*value="([^"]*)"', document)
        assert found, "Missing form field " + name
        return html.unescape(found.group(1))

    def check(name, condition):
        nonlocal passed
        assert condition, name
        passed += 1
        print("PASS " + name)

    def login(browser, identifier, password):
        status, _, page = request(browser, "/login")
        assert status == 200
        assert request(browser, "/login", dict(username=identifier, password=password,
                                              csrfToken=field(page, "csrfToken")))[0] == 302
        return field(request(browser, "/products")[2], "csrfToken")

    def create_customer():
        email = secrets.token_hex(12) + "@example.test"
        password = secrets.token_urlsafe(20)
        salt = secrets.token_bytes(16)
        digest = hashlib.pbkdf2_hmac("sha256", password.encode(), salt, 100000)
        encoded = "100000:" + base64.b64encode(salt).decode() + ":" + base64.b64encode(digest).decode()
        sql("INSERT INTO accounts(email,display_name,role,password_hash) VALUES (" + literal(email)
            + ",'Fulfillment Test','CUSTOMER'," + literal(encoded) + ")")
        owner = int(sql("SELECT id FROM accounts WHERE email=" + literal(email)))
        owners.append(owner)
        browser = client()
        return owner, browser, login(browser, email, password)

    try:
        backup = sql("SELECT JSON_OBJECT('bank_name',bank_name,'account_number',account_number,"
                     "'account_holder',account_holder) FROM payment_settings WHERE id=1")
        bank_before = json.loads(backup) if backup else {}
        sql("INSERT INTO payment_settings(id,bank_name,account_number,account_holder) "
            "VALUES(1,'Fixture Bank','0000000001','TEST SHOP') ON DUPLICATE KEY UPDATE "
            "bank_name=VALUES(bank_name),account_number=VALUES(account_number),account_holder=VALUES(account_holder)")
        owner, customer, customer_token = create_customer()
        other_owner, other, other_token = create_customer()
        manager, second_manager = client(), client()
        manager_token = login(manager, "managerdemo", "manager123")
        second_manager_token = login(second_manager, "managerdemo", "manager123")
        product, stock, sales = map(int, sql("SELECT id,stock,sales_count FROM products WHERE active=1 "
                                           "AND stock>=3 ORDER BY id DESC LIMIT 1").split("\t"))
        sql("UPDATE payment_settings SET bank_name='',account_number='',account_holder='' WHERE id=1")
        first_detail = request(customer, "/products?id=" + str(product))[2]
        assert request(customer, "/products", dict(action="buy", id=product, quantity=1,
                                                    csrfToken=field(first_detail, "csrfToken")))[0] == 302
        first_checkout = request(customer, "/checkout")[2]
        missing_bank = dict(csrfToken=field(first_checkout, "csrfToken"), requestKey=field(first_checkout, "requestKey"),
                            recipient="Fulfillment Tester", phone="0912345678", address="Test address", paymentMethod="BANK_TRANSFER")
        check("bank payment requires configured receiving details", request(customer, "/checkout", missing_bank)[0] == 400
              and sql("SELECT COUNT(*) FROM orders WHERE customer_id=" + str(owner)) == "0")
        sql("UPDATE payment_settings SET bank_name='Fixture Bank',account_number='0000000001',account_holder='TEST SHOP' WHERE id=1")

        def purchase(method):
            detail = request(customer, "/products?id=" + str(product))[2]
            assert request(customer, "/products", dict(action="buy", id=product, quantity=1,
                                                        csrfToken=field(detail, "csrfToken")))[0] == 302
            status, _, checkout = request(customer, "/checkout")
            assert status == 200
            values = dict(csrfToken=field(checkout, "csrfToken"), requestKey=field(checkout, "requestKey"),
                          recipient="Fulfillment Tester", phone="0912345678", address="Test address", paymentMethod=method,
                          paymentStatus="PAID")
            invalid = dict(values, paymentMethod="PAID")
            before = sql("SELECT COUNT(*) FROM orders WHERE customer_id=" + str(owner))
            check("forged payment choice cannot create an order", request(customer, "/checkout", invalid)[0] == 400
                  and sql("SELECT COUNT(*) FROM orders WHERE customer_id=" + str(owner)) == before)
            status, _, _ = request(customer, "/checkout", values)
            assert status == 302
            order = int(sql("SELECT id FROM orders WHERE customer_id=" + str(owner)
                            + " AND request_key=" + literal(values["requestKey"])))
            return order, values

        cod, cod_payload = purchase("COD")
        bank, bank_payload = purchase("BANK_TRANSFER")
        check("COD and bank method persist as unpaid", sql("SELECT payment_method,payment_status FROM orders "
              "WHERE id IN(" + str(cod) + "," + str(bank) + ") ORDER BY id") == "COD\tUNPAID\nBANK_TRANSFER\tUNPAID")
        check("bank choice never marks itself paid", sql("SELECT payment_status FROM orders WHERE id=" + str(bank)) == "UNPAID")
        check("unpaid bank order cannot ship", request(manager, "/admin/orders", dict(id=bank, status="CONFIRMED", csrfToken=manager_token))[0] == 302
              and request(manager, "/admin/orders", dict(id=bank, status="SHIPPING", csrfToken=manager_token))[0] == 409
              and sql("SELECT status FROM orders WHERE id=" + str(bank)) == "CONFIRMED")
        check("checkout replay preserves the original payment choice", request(customer, "/checkout", dict(bank_payload, paymentMethod="COD"))[0] == 302
              and sql("SELECT payment_method FROM orders WHERE id=" + str(bank)) == "BANK_TRANSFER")
        detail = request(customer, "/orders?id=" + str(bank))[2]
        check("bank instructions are visible on the placed order", "Fixture Bank" in detail and "0000000001" in detail and "TEST SHOP" in detail)
        customer_token = field(detail, "csrfToken")
        check("payment confirmation requires manager", request(customer, "/admin/orders", dict(action="payment", id=bank, csrfToken=customer_token))[0] == 403)
        check("payment confirmation requires CSRF", request(manager, "/admin/orders", dict(action="payment", id=bank, csrfToken="bad"))[0] == 403)
        payment = dict(action="payment", id=bank, csrfToken=manager_token)
        check("manager can confirm a bank payment", request(manager, "/admin/orders", payment)[0] == 302
              and sql("SELECT payment_status FROM orders WHERE id=" + str(bank)) == "PAID")
        check("payment confirmation can be retried without duplicate audit", request(manager, "/admin/orders", payment)[0] == 302
              and sql("SELECT COUNT(*) FROM order_payment_confirmations WHERE order_id=" + str(bank)) == "1")
        created = sql("SELECT DATE(created_at),DATE_ADD(DATE(created_at),INTERVAL 3 DAY),"
                      "DATE_ADD(DATE(created_at),INTERVAL 5 DAY) FROM orders WHERE id=" + str(bank)).split("\t")
        detail = request(customer, "/orders?id=" + str(bank))[2]
        for date in created[1:]:
            y, m, d = date.split("-")
            assert d + "/" + m in detail or date in detail, "Estimated delivery boundary missing"
        check("estimated delivery is placed date plus three to five days", True)

        today = sql("SELECT DATE(CURRENT_TIMESTAMP)")
        tomorrow = sql("SELECT DATE_ADD(DATE(CURRENT_TIMESTAMP),INTERVAL 1 DAY)")
        for browser in [customer, manager]:
            route = "/orders" if browser is customer else "/admin/orders"
            check("date range accepts shop opening through today", request(browser, route + "?from=2026-01-01&to=" + today)[0] == 200)
            check("date before opening is rejected", request(browser, route + "?from=2025-12-31")[0] == 400)
            check("future filter date is rejected", request(browser, route + "?to=" + tomorrow)[0] == 400)

        for state in ["CONFIRMED", "SHIPPING"]:
            assert request(manager, "/admin/orders", dict(id=cod, status=state, csrfToken=manager_token))[0] == 302
        check("other customer cannot confirm delivery", request(other, "/orders", dict(action="receive", id=cod, csrfToken=other_token))[0] == 404)
        check("delivery confirmation requires CSRF", request(customer, "/orders", dict(action="receive", id=cod, csrfToken="bad"))[0] == 403)
        receive = dict(action="receive", id=cod, csrfToken=customer_token)
        check("customer confirms receipt and starts return window", request(customer, "/orders", receive)[0] == 302
              and sql("SELECT status,payment_status,received_at IS NOT NULL FROM orders WHERE id=" + str(cod)) == "COMPLETED\tPAID\t1")
        received = sql("SELECT received_at FROM orders WHERE id=" + str(cod))
        check("receipt replay keeps the first timestamp", request(customer, "/orders", receive)[0] == 302
              and sql("SELECT received_at FROM orders WHERE id=" + str(cod)) == received)

        def fixture(status="COMPLETED", age="INTERVAL 1 DAY", known=True):
            key = str(uuid4())
            stamp = "DATE_SUB(CURRENT_TIMESTAMP," + age + ")" if known else "NULL"
            sql("INSERT INTO orders(customer_id,request_key,recipient,phone,address,status,total,payment_method,payment_status,received_at) "
                "VALUES(" + str(owner) + "," + literal(key) + ",'Return Fixture','0912345678','Test address',"
                + literal(status) + ",1000,'COD','PAID'," + stamp + ")")
            return int(sql("SELECT id FROM orders WHERE customer_id=" + str(owner) + " AND request_key=" + literal(key)))

        accepted, rejected, concurrent = fixture(), fixture(), fixture()
        expired = fixture(age="INTERVAL 8 DAY")
        unknown = fixture(known=False)
        pending = fixture(status="PENDING", known=False)
        cancelled_bank = fixture(status="CANCELLED", known=False)
        sql("UPDATE orders SET payment_method='BANK_TRANSFER',payment_status='UNPAID' WHERE id=" + str(cancelled_bank))
        check("cancelled orders cannot receive payment confirmation", request(manager, "/admin/orders", dict(action="payment", id=cancelled_bank, csrfToken=manager_token))[0] == 409
              and sql("SELECT payment_status FROM orders WHERE id=" + str(cancelled_bank)) == "UNPAID")
        near_limit = fixture(age="INTERVAL 10079 MINUTE")
        beyond_limit = fixture(age="INTERVAL 10081 MINUTE")
        historical = fixture(known=False)
        sql("INSERT INTO order_events(order_id,status,actor_id,actor_role,created_at) VALUES("
            + str(historical) + ",'COMPLETED'," + str(owner) + ",'CUSTOMER',DATE_SUB(CURRENT_TIMESTAMP,INTERVAL 2 DAY))")
        historical_time = sql("SELECT created_at FROM order_events WHERE order_id=" + str(historical))
        result = subprocess.run(mysql[:-1], input=Path("sql/010-order-fulfillment.sql").read_bytes(), capture_output=True)
        check("migration uses actual historical completion events", result.returncode == 0
              and sql("SELECT received_at FROM orders WHERE id=" + str(historical)) == historical_time)
        check("migration never invents missing receipt timestamps", sql("SELECT received_at IS NULL FROM orders WHERE id=" + str(unknown)) == "1")
        check("migration retry preserves an existing receipt timestamp", sql("SELECT received_at FROM orders WHERE id=" + str(cod)) == received)

        def return_request(order, reason="Speaker condition needs review", browser=customer, token=customer_token):
            return request(browser, "/returns", dict(action="request", id=order, reason=reason, csrfToken=token))

        def return_error(result, browser, order, admin=False):
            if result[0] != 302:
                return False
            route = "/admin/orders?id=" if admin else "/orders?id="
            return 'data-return-error' in request(browser, route + str(order))[2]

        check("GET cannot mutate return requests", request(customer, "/returns?action=request&id=" + str(accepted))[0] == 405)
        check("return request requires CSRF", return_request(accepted, token="bad")[0] == 403)
        check("return request enforces ownership", return_request(accepted, browser=other, token=other_token)[0] == 404)
        check("return reason is required", return_error(return_request(accepted, reason="  "), customer, accepted)
              and sql("SELECT COUNT(*) FROM order_returns WHERE order_id=" + str(accepted)) == "0")
        check("return reason has a length bound", return_error(return_request(accepted, reason="x" * 1001), customer, accepted)
              and sql("SELECT COUNT(*) FROM order_returns WHERE order_id=" + str(accepted)) == "0")
        for label, order in [("expired", expired), ("unknown receipt timestamp", unknown), ("uncompleted", pending), ("beyond 168 hours", beyond_limit)]:
            check(label + " return is rejected", return_error(return_request(order), customer, order)
                  and sql("SELECT COUNT(*) FROM order_returns WHERE order_id=" + str(order)) == "0")
        check("return just inside 168 hours is accepted", return_request(near_limit)[0] == 302)
        reason = "<script>window.returnXss=1</script> Product is damaged"
        check("eligible customer creates one return request", return_request(accepted, reason=reason)[0] == 302)
        pending_list = request(manager, "/admin/orders?return_pending=1")[2]
        check("manager discovers requested returns in the order list", '?id=' + str(accepted) + '&amp;back=' in pending_list)
        check("manager pending orders include return requests", '?id=' + str(accepted) + '&amp;back=' in request(manager, "/admin/orders?work=returns")[2])
        check("customer pending purchases stay separate from returns", '?id=' + str(accepted) + '&amp;back=' not in request(customer, "/orders?status=PENDING")[2])
        def metrics():
            document = request(manager, "/admin/dashboard")[2]
            return {key: int(value) for key, value in re.findall(r'data-metric="([^"]+)" data-value="(\d+)"', document)}
        def revenue():
            return int(sql("SELECT COALESCE(SUM(total),0) FROM orders WHERE status='COMPLETED'"))
        queued = metrics()
        check("dashboard pending count includes requested returns without duplicates", queued["pending"] == int(sql(
            "SELECT COUNT(*) FROM orders WHERE status='PENDING' OR payment_status='REFUND_PENDING' OR EXISTS (SELECT 1 FROM order_returns r WHERE r.order_id=orders.id AND r.status='REQUESTED')")))
        check("customer cannot request the manager return queue", request(customer, "/orders?return_pending=1")[0] == 400)
        check("return queue rejects invalid filter values", request(manager, "/admin/orders?return_pending=abc")[0] == 400)
        assert return_request(accepted, reason="Changed reason")[0] == 302
        check("duplicate request preserves first reason", sql("SELECT COUNT(*) FROM order_returns WHERE order_id=" + str(accepted)) == "1"
              and sql("SELECT reason FROM order_returns WHERE order_id=" + str(accepted)) == reason)
        detail = request(customer, "/orders?id=" + str(accepted))[2]
        check("return content is safely escaped", "&lt;script&gt;" in detail and "<script>window.returnXss" not in detail)
        before_inventory = sql("SELECT id,stock,sales_count FROM products ORDER BY id")
        approve = dict(action="approve", id=accepted, response="Full return and refund confirmed", csrfToken=manager_token)
        before_revenue = revenue()
        before_received = sql("SELECT received_at FROM orders WHERE id=" + str(accepted))
        check("customer cannot approve returns", request(customer, "/admin/returns", dict(approve, csrfToken=customer_token))[0] == 403)
        check("return decision requires CSRF", request(manager, "/admin/returns", dict(approve, csrfToken="bad"))[0] == 403)
        check("manager approves a requested return", request(manager, "/admin/returns", approve)[0] == 302
              and sql("SELECT status FROM order_returns WHERE order_id=" + str(accepted)) == "APPROVED")
        check("approved return atomically changes order and payment status", sql("SELECT status,payment_status FROM orders WHERE id=" + str(accepted)) == "RETURNED\tREFUNDED")
        check("approved return is excluded from completed revenue", revenue() == before_revenue - 1000 and metrics()["revenue"] == before_revenue - 1000)
        check("approved return leaves completed and review filters", '?id=' + str(accepted) + '&amp;back=' not in request(manager, "/admin/orders?status=COMPLETED")[2]
              and '?id=' + str(accepted) + '&amp;back=' not in request(manager, "/admin/orders?work=returns")[2])
        check("returned filter and customer detail expose the refund", '?id=' + str(accepted) + '&amp;back=' in request(customer, "/orders?status=RETURNED")[2]
              and 'data-status="RETURNED"' in request(customer, "/orders?id=" + str(accepted))[2]
              and 'data-payment="REFUNDED"' in request(customer, "/orders?id=" + str(accepted))[2])
        check("refund records one timeline event and preserves receipt", sql("SELECT COUNT(*) FROM order_events WHERE status='RETURNED' AND order_id=" + str(accepted)) == "1"
              and sql("SELECT received_at FROM orders WHERE id=" + str(accepted)) == before_received)
        check("decided return leaves the pending manager queue", '?id=' + str(accepted) + '&amp;back=' not in request(manager, "/admin/orders?return_pending=1")[2])
        saved = sql("SELECT status,response,decided_at,decided_by FROM order_returns WHERE order_id=" + str(accepted))
        check("approval retry preserves first response and timestamp", request(manager, "/admin/returns", dict(approve, response="Retry"))[0] == 302
              and sql("SELECT status,response,decided_at,decided_by FROM order_returns WHERE order_id=" + str(accepted)) == saved)
        check("approval retry does not subtract revenue or duplicate the refund event", revenue() == before_revenue - 1000
              and sql("SELECT COUNT(*) FROM order_events WHERE status='RETURNED' AND order_id=" + str(accepted)) == "1")
        check("conflicting decision cannot overwrite approval", return_error(request(manager, "/admin/returns", dict(approve, action="reject", response="Late reject")), manager, accepted, True)
              and sql("SELECT status,response,decided_at,decided_by FROM order_returns WHERE order_id=" + str(accepted)) == saved)
        assert return_request(rejected)[0] == 302
        check("rejecting a return requires a response", return_error(request(manager, "/admin/returns", dict(action="reject", id=rejected, response="", csrfToken=manager_token)), manager, rejected, True)
              and sql("SELECT status FROM order_returns WHERE order_id=" + str(rejected)) == "REQUESTED")
        reply = "Return reason does not match the supplied order information"
        rejected_before = sql("SELECT status,payment_status,total,received_at FROM orders WHERE id=" + str(rejected))
        rejected_revenue = revenue()
        check("manager rejects with a customer-visible explanation", request(manager, "/admin/returns", dict(action="reject", id=rejected, response=reply, csrfToken=manager_token))[0] == 302
              and reply in request(customer, "/orders?id=" + str(rejected))[2])
        check("rejection preserves completed order payment and revenue", sql("SELECT status,payment_status,total,received_at FROM orders WHERE id=" + str(rejected)) == rejected_before
              and revenue() == rejected_revenue and metrics()["revenue"] == rejected_revenue)
        check("rejected return stays completed with a distinguishing badge", '?id=' + str(rejected) + '&amp;back=' in request(customer, "/orders?status=COMPLETED")[2]
              and 'data-return="REJECTED"' in request(customer, "/orders?id=" + str(rejected))[2])
        assert return_request(concurrent)[0] == 302
        with ThreadPoolExecutor(max_workers=2) as pool:
            first = pool.submit(request, manager, "/admin/returns", dict(action="approve", id=concurrent, response="Accepted", csrfToken=manager_token))
            second = pool.submit(request, second_manager, "/admin/returns", dict(action="reject", id=concurrent, response="Rejected", csrfToken=second_manager_token))
            outcomes = [first.result()[0], second.result()[0]]
        manager_error = 'data-return-error' in request(manager, "/admin/orders?id=" + str(concurrent))[2]
        second_manager_error = 'data-return-error' in request(second_manager, "/admin/orders?id=" + str(concurrent))[2]
        decision = sql("SELECT status,response FROM order_returns WHERE order_id=" + str(concurrent))
        check("concurrent conflicting decisions have one winner", outcomes == [302, 302]
              and manager_error != second_manager_error and decision in ["APPROVED\tAccepted", "REJECTED\tRejected"])
        expected_state = "RETURNED\tREFUNDED" if decision.startswith("APPROVED") else "COMPLETED\tPAID"
        check("concurrent decision keeps order and payment consistent", sql("SELECT status,payment_status FROM orders WHERE id=" + str(concurrent)) == expected_state)
        check("return approval leaves stock unchanged before physical return", sql("SELECT id,stock,sales_count FROM products ORDER BY id") == before_inventory)
        bank_return = fixture()
        sql("UPDATE orders SET payment_method='BANK_TRANSFER' WHERE id=" + str(bank_return))
        assert return_request(bank_return)[0] == 302
        assert request(manager, "/admin/returns", dict(approve, id=bank_return))[0] == 302
        check("refunded bank payment cannot be reconfirmed", request(manager, "/admin/orders", dict(action="payment", id=bank_return, csrfToken=manager_token))[0] == 409
              and sql("SELECT payment_status FROM orders WHERE id=" + str(bank_return)) == "REFUNDED")

        rollback = fixture()
        assert return_request(rollback)[0] == 302
        sql("INSERT INTO order_events(order_id,status,actor_role) VALUES(" + str(rollback) + ",'RETURNED','SYSTEM')")
        check("refund failure rolls back order payment and return decision together", request(manager, "/admin/returns", dict(approve, id=rollback))[0] == 503
              and sql("SELECT status,payment_status FROM orders WHERE id=" + str(rollback)) == "COMPLETED\tPAID"
              and sql("SELECT status FROM order_returns WHERE order_id=" + str(rollback)) == "REQUESTED")

        legacy, legacy_rejected = fixture(), fixture()
        sql("INSERT INTO order_returns(order_id,status,reason,response,decided_at) VALUES (" + str(legacy)
            + ",'APPROVED','Legacy approved','Legacy reply',DATE_SUB(CURRENT_TIMESTAMP,INTERVAL 1 HOUR)),("
            + str(legacy_rejected) + ",'REJECTED','Legacy rejected','Legacy refusal',CURRENT_TIMESTAMP)")
        legacy_time = sql("SELECT decided_at FROM order_returns WHERE order_id=" + str(legacy))
        legacy_revenue = revenue()
        for attempt in range(2):
            result = subprocess.run(mysql[:-1], input=Path("sql/012-return-refunds.sql").read_bytes(), capture_output=True)
            check("refund migration preserves legacy decisions and is idempotent " + str(attempt + 1), result.returncode == 0
                  and sql("SELECT status,payment_status FROM orders WHERE id=" + str(legacy)) == "RETURNED\tREFUNDED"
                  and sql("SELECT COUNT(*) FROM order_events WHERE status='RETURNED' AND order_id=" + str(legacy)) == "1"
                  and sql("SELECT created_at FROM order_events WHERE status='RETURNED' AND order_id=" + str(legacy)) == legacy_time
                  and sql("SELECT status,payment_status FROM orders WHERE id=" + str(legacy_rejected)) == "COMPLETED\tPAID"
                  and revenue() == legacy_revenue - 1000)
        cancellation_inventory = sql("SELECT stock,sales_count FROM products WHERE id=" + str(product))
        unpaid, _ = purchase("BANK_TRANSFER")
        assert request(manager, "/admin/orders", dict(id=unpaid, status="CONFIRMED", csrfToken=manager_token))[0] == 302
        cancel_detail = request(manager, "/admin/orders?id=" + str(unpaid))[2]
        check("confirmed unpaid bank order has a separate cancel control", 'class="order-cancel manager-cancel"' in cancel_detail
              and 'name="status" value="CANCELLED"' in cancel_detail)
        cancellation = dict(id=unpaid, status="CANCELLED", note="Customer did not pay", csrfToken=manager_token)
        check("manager cancellation requires CSRF", request(manager, "/admin/orders", dict(cancellation, csrfToken="bad"))[0] == 403)
        check("customer cannot use manager cancellation", request(customer, "/admin/orders", dict(cancellation, csrfToken=customer_token))[0] == 403)
        check("manager can cancel an unpaid confirmed bank order", request(manager, "/admin/orders", cancellation)[0] == 302
              and sql("SELECT status,payment_status FROM orders WHERE id=" + str(unpaid)) == "CANCELLED\tUNPAID"
              and sql("SELECT stock,sales_count FROM products WHERE id=" + str(product)) == cancellation_inventory)
        check("cancellation retry restores stock only once", request(manager, "/admin/orders", cancellation)[0] == 302
              and sql("SELECT stock,sales_count FROM products WHERE id=" + str(product)) == cancellation_inventory
              and sql("SELECT COUNT(*) FROM order_events WHERE order_id=" + str(unpaid) + " AND status='CANCELLED'") == "1"
              and sql("SELECT COUNT(*) FROM inventory_movements WHERE HEX(reason)=" + literal(("Hủy đơn TS-" + str(unpaid)).encode("utf-8").hex().upper())) == "1")
        check("cancelled order shows the reason and hides cancel and payment confirmation", "Customer did not pay" in request(customer, "/orders?id=" + str(unpaid))[2]
              and 'class="order-cancel manager-cancel"' not in request(manager, "/admin/orders?id=" + str(unpaid))[2]
              and 'class="payment-confirm"' not in request(manager, "/admin/orders?id=" + str(unpaid))[2])
        shipped = fixture(status="SHIPPING", known=False)
        check("shipped orders cannot be cancelled", request(manager, "/admin/orders", dict(cancellation, id=shipped))[0] == 409
              and 'class="order-cancel manager-cancel"' not in request(manager, "/admin/orders?id=" + str(shipped))[2])
        print("RESULT " + str(passed) + " PASS, 0 FAIL")
    finally:
        if unpaid is not None:
            sql("DELETE FROM inventory_movements WHERE product_id=" + str(product)
                + " AND HEX(reason)=" + literal(("Hủy đơn TS-" + str(unpaid)).encode("utf-8").hex().upper()))
        if owners:
            ids = ",".join(map(str, owners))
            sql("DELETE FROM order_returns WHERE order_id IN(SELECT id FROM orders WHERE customer_id IN(" + ids + "))")
            sql("DELETE FROM order_items WHERE order_id IN(SELECT id FROM orders WHERE customer_id IN(" + ids + "))")
            sql("DELETE FROM orders WHERE customer_id IN(" + ids + ")")
            sql("DELETE FROM inventory_movements WHERE actor_id IN(" + ids + ")")
            sql("DELETE FROM accounts WHERE id IN(" + ids + ")")
        if product is not None:
            sql("UPDATE products SET stock=" + str(stock) + ",sales_count=" + str(sales) + " WHERE id=" + str(product))
        if bank_before is not None:
            if bank_before:
                sql("UPDATE payment_settings SET bank_name=" + literal(bank_before["bank_name"])
                    + ",account_number=" + literal(bank_before["account_number"])
                    + ",account_holder=" + literal(bank_before["account_holder"]) + " WHERE id=1")
            else:
                sql("DELETE FROM payment_settings WHERE id=1")
        print("RESTORED disposable fulfillment fixtures")


if __name__ == "__main__":
    main()
