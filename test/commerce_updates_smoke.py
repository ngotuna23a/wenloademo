"""Money, sales counters and expiry regressions on the disposable database only."""
import argparse
import base64
from concurrent.futures import ThreadPoolExecutor
import hashlib
import http.cookiejar
import json
import re
import secrets
import subprocess
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path
from uuid import uuid4
from fulfillment_smoke import NoRedirect

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--disposable-db', action='store_true', required=True)
parser.add_argument('--serverless', action='store_true', help='Trigger expiry through bounded test requests, not a scheduler')
args = parser.parse_args()
base = 'http://127.0.0.1:18081/Webbanloa'
mysql = [r'C:\xampp\mysql\bin\mysql.exe', '--no-defaults', '--protocol=TCP', '--host=127.0.0.1', '--port=13316',
         '--user=root', '--default-character-set=utf8mb4', '--batch', '--skip-column-names', 'webloa_redesign_verify']
owner = product = None
orders = []
trigger = 'commerce_refund_' + secrets.token_hex(6)
passed = 0

def sql(query):
    result = subprocess.run(mysql, input=query, capture_output=True, encoding='utf-8')
    assert result.returncode == 0, result.stderr
    return result.stdout.strip()

def client():
    return urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()), NoRedirect())

def request(browser, path, values=None):
    try:
        response = browser.open(base + path, None if values is None else urllib.parse.urlencode(values).encode(), timeout=20)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        return response.status, response.read().decode('utf-8')

def field(document, name):
    return re.search(r'name="' + name + r'"[^>]*value="([^"]*)"', document).group(1)

def login(browser, user, password):
    token = field(request(browser, '/login')[1], 'csrfToken')
    assert request(browser, '/login', dict(username=user, password=password, csrfToken=token))[0] == 302
    return field(request(browser, '/products')[1], 'csrfToken')

def check(label, condition):
    global passed
    assert condition, label
    passed += 1
    print('PASS ' + label, flush=True)

def purchase(method):
    assert request(buyer, '/products', dict(action='buy', id=product, quantity=2, csrfToken=token))[0] == 302
    checkout = request(buyer, '/checkout')[1]
    key = field(checkout, 'requestKey')
    assert request(buyer, '/checkout', dict(csrfToken=token, requestKey=key, recipient='Commerce fixture',
            phone='0900000000', address='Test address', paymentMethod=method))[0] == 302
    order = int(sql("SELECT id FROM orders WHERE customer_id=" + str(owner) + " AND request_key='" + key + "'"))
    orders.append(order)
    return order

def state(order, value):
    return request(manager, '/admin/orders', dict(id=order, status=value, csrfToken=manager_token))[0]

def inventory():
    return tuple(map(int, sql('SELECT stock,sales_count FROM products WHERE id=' + str(product)).split()))

try:
    email, password = secrets.token_hex(12) + '@example.test', secrets.token_urlsafe(20)
    salt = secrets.token_bytes(16)
    digest = hashlib.pbkdf2_hmac('sha256', password.encode(), salt, 100000)
    encoded = '100000:' + base64.b64encode(salt).decode() + ':' + base64.b64encode(digest).decode()
    sql("INSERT INTO accounts(email,display_name,role,password_hash) VALUES ('" + email + "','Commerce fixture','CUSTOMER','" + encoded + "')")
    owner = int(sql("SELECT id FROM accounts WHERE email='" + email + "'"))
    buyer, manager, second = client(), client(), client()
    token = login(buyer, email, password)
    manager_token = login(manager, 'managerdemo', 'manager123')
    second_token = login(second, 'managerdemo', 'manager123')
    product, stock, sold, original, discount = map(int, sql('SELECT id,stock,sales_count,price,discount_percent FROM products WHERE active=1 AND stock>=12 AND discount_percent>0 ORDER BY id DESC LIMIT 1').split())
    paid = purchase('BANK_TRANSFER')
    check('placing reserves inventory without increasing completed sales', inventory() == (stock - 2, sold))
    check('original price and effective price are snapshotted', sql('SELECT original_price,unit_price FROM order_items WHERE order_id=' + str(paid)) == str(original) + '\t' + str(original * (100 - discount) // 100))
    check('bank order deadline is 24 hours after placement', sql('SELECT ABS(TIMESTAMPDIFF(SECOND,created_at,payment_due_at)-86400)<5 FROM orders WHERE id=' + str(paid)) == '1')
    frozen = sql('SELECT original_price,unit_price FROM order_items WHERE order_id=' + str(paid))
    sql('UPDATE products SET price=price+10000,discount_percent=0 WHERE id=' + str(product))
    detail = request(buyer, '/orders?id=' + str(paid))[1]
    check('history keeps original savings after catalog price changes', 'Tổng giá gốc' in detail and 'Đã tiết kiệm' in detail and sql('SELECT original_price,unit_price FROM order_items WHERE order_id=' + str(paid)) == frozen)
    sql('UPDATE products SET price=' + str(original) + ',discount_percent=' + str(discount) + ' WHERE id=' + str(product))
    payload = dict(action='payment', id=paid, csrfToken=manager_token)
    assert request(manager, '/admin/orders', payload)[0] == 302
    assert request(manager, '/admin/orders', payload)[0] == 302
    check('payment notification and audit are idempotent', sql("SELECT COUNT(*) FROM order_notifications WHERE order_id=" + str(paid) + " AND event_type='PAYMENT_CONFIRMED'") == '1')
    assert state(paid, 'CANCELLED') == 302
    check('paid cancellation restores stock and waits for refund', inventory() == (stock, sold) and sql('SELECT payment_status FROM orders WHERE id=' + str(paid)) == 'REFUND_PENDING')
    check('refund pending order stays discoverable in manager work queue', '?id=' + str(paid) + '&amp;back=' in request(manager, '/admin/orders?work=refunds')[1])
    refund = dict(action='refund', id=paid, note='Bank reference 123 <script>alert(1)</script>', csrfToken=manager_token)
    check('refund requires manager', request(buyer, '/admin/orders', dict(refund, csrfToken=token))[0] == 403)
    check('refund requires CSRF', request(manager, '/admin/orders', dict(refund, csrfToken='bad'))[0] == 403)
    check('refund requires a note', request(manager, '/admin/orders', dict(refund, note=''))[0] == 400)
    sql("DELIMITER $$\nCREATE TRIGGER " + trigger + " BEFORE INSERT ON order_notifications FOR EACH ROW BEGIN IF NEW.order_id=" + str(paid)
        + " AND NEW.event_type='REFUND_CONFIRMED' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Fixture rollback'; END IF; END$$\nDELIMITER ;")
    try:
        check('notification failure rolls refund and receipt back together', request(manager, '/admin/orders', refund)[0] == 503
              and sql('SELECT payment_status FROM orders WHERE id=' + str(paid)) == 'REFUND_PENDING'
              and sql('SELECT COUNT(*) FROM order_refund_confirmations WHERE order_id=' + str(paid)) == '0')
    finally:
        sql('DROP TRIGGER IF EXISTS ' + trigger)
    with ThreadPoolExecutor(max_workers=2) as pool:
        results = list(pool.map(lambda args: request(*args)[0], [(manager, '/admin/orders', refund), (second, '/admin/orders', dict(refund, csrfToken=second_token))]))
    check('concurrent refund confirmations succeed once', results == [302, 302] and sql('SELECT COUNT(*) FROM order_refund_confirmations WHERE order_id=' + str(paid)) == '1')
    check('refund has no second stock or sales adjustment', inventory() == (stock, sold))
    check('refund creates one notification and payment state', sql("SELECT COUNT(*) FROM order_notifications WHERE order_id=" + str(paid) + " AND event_type='REFUND_CONFIRMED'") == '1' and sql('SELECT payment_status FROM orders WHERE id=' + str(paid)) == 'REFUNDED')
    receipt = request(buyer, '/orders?id=' + str(paid))[1]
    check('customer sees escaped refund receipt', 'Bank reference 123 &lt;script&gt;' in receipt and 'Xác nhận hoàn tiền' in receipt)
    complete = purchase('COD')
    check('unpaid COD cannot be marked refunded', request(manager, '/admin/orders', dict(refund, id=complete))[0] == 409)
    for value in ['CONFIRMED', 'SHIPPING', 'COMPLETED']:
        assert state(complete, value) == 302
    check('completed sales increment exactly once', inventory() == (stock - 2, sold + 2) and state(complete, 'COMPLETED') == 302 and inventory() == (stock - 2, sold + 2))
    assert request(buyer, '/returns', dict(action='request', id=complete, reason='Damaged speaker', csrfToken=token))[0] == 302
    assert request(manager, '/admin/returns', dict(action='approve', id=complete, response='Accepted', csrfToken=manager_token))[0] == 302
    assert request(manager, '/admin/returns', dict(action='approve', id=complete, response='Again', csrfToken=manager_token))[0] == 302
    check('returned units are removed from sold count once without restocking', inventory() == (stock - 2, sold))
    legacy = purchase('COD')
    sql('UPDATE order_items SET original_price=NULL WHERE order_id=' + str(legacy))
    check('legacy order never invents original savings', 'Đã tiết kiệm' not in request(buyer, '/orders?id=' + str(legacy))[1])
    expired = purchase('BANK_TRANSFER')
    confirmed = purchase('BANK_TRANSFER')
    assert state(confirmed, 'CONFIRMED') == 302
    future = purchase('BANK_TRANSFER')
    sql('UPDATE orders SET payment_due_at=DATE_SUB(CURRENT_TIMESTAMP,INTERVAL 1 SECOND) WHERE id IN(' + ','.join(map(str, [expired, confirmed, legacy, paid])) + ')')
    check('expired payment cannot be confirmed', request(manager, '/admin/orders', dict(payload, id=expired))[0] == 409)
    before_expiry = inventory()
    deadline = time.monotonic() + 85
    while time.monotonic() < deadline:
        if args.serverless:
            request(buyer, '/orders')
        if sql("SELECT COUNT(*) FROM orders WHERE id IN(" + str(expired) + ',' + str(confirmed) + ") AND status='CANCELLED'") == '2':
            break
        time.sleep(2)
    check('request cleanup cancels overdue bank orders' if args.serverless else 'scheduler cancels pending and confirmed overdue bank orders', sql("SELECT COUNT(*) FROM orders WHERE id IN(" + str(expired) + ',' + str(confirmed) + ") AND status='CANCELLED'") == '2')
    check('expiry restores only expired reservations and leaves COD and future orders', inventory() == (before_expiry[0] + 4, sold) and sql('SELECT status FROM orders WHERE id=' + str(legacy)) == 'PENDING' and sql('SELECT status FROM orders WHERE id=' + str(future)) == 'PENDING')
    check('expiry records one event and notification per order', sql("SELECT COUNT(*) FROM order_events WHERE order_id IN(" + str(expired) + ',' + str(confirmed) + ") AND status='CANCELLED'") == '2' and sql("SELECT COUNT(*) FROM order_notifications WHERE order_id IN(" + str(expired) + ',' + str(confirmed) + ") AND event_type='CANCELLED'") == '2')
    stock_before_retry = inventory()
    assert state(expired, 'CANCELLED') == 302
    check('expiry cancellation retry keeps inventory unchanged', inventory() == stock_before_retry)
    check('guest cannot read manager inbox', request(client(), '/admin/chat?inbox=1')[0] in (302, 403))
    check('customer cannot read manager inbox', request(buyer, '/admin/chat?summary=1')[0] == 403)
    check('manager inbox returns unread summary and contacts', 'items' in json.loads(request(manager, '/admin/chat?inbox=1')[1]) and 'unread' in json.loads(request(manager, '/admin/chat?summary=1')[1]))
    print('COMMERCE_UPDATES_PASS ' + str(passed))
finally:
    sql('DROP TRIGGER IF EXISTS ' + trigger)
    if owner:
        ids = sql('SELECT id FROM orders WHERE customer_id=' + str(owner)).split()
        if ids:
            reasons = []
            for order in ids:
                reasons += ["'" + ('Đặt đơn TS-' + order).encode().hex().upper() + "'", "'" + ('Hủy đơn TS-' + order).encode().hex().upper() + "'"]
            sql('DELETE FROM inventory_movements WHERE HEX(reason) IN(' + ','.join(reasons) + ')')
        sql('DELETE FROM order_items WHERE order_id IN(SELECT id FROM orders WHERE customer_id=' + str(owner) + ')')
        sql('DELETE FROM orders WHERE customer_id=' + str(owner))
        sql('DELETE FROM accounts WHERE id=' + str(owner))
    if product is not None:
        sql('UPDATE products SET stock=' + str(stock) + ',sales_count=' + str(sold) + ',price=' + str(original) + ',discount_percent=' + str(discount) + ' WHERE id=' + str(product))
    print('RESTORED commerce fixtures')
