"""Order notification ownership, persistence and transactional delivery on the disposable shop."""
import argparse
import base64
import hashlib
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
from fulfillment_smoke import NoRedirect

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--disposable-db', action='store_true', required=True)
parser.parse_args()
base = 'http://127.0.0.1:18081/Webbanloa'
mysql = [r'C:\xampp\mysql\bin\mysql.exe', '--no-defaults', '--protocol=TCP', '--host=127.0.0.1', '--port=13316',
         '--user=root', '--default-character-set=utf8mb4', '--batch', '--skip-column-names', 'webloa_redesign_verify']
owners = []
product = None
passed = 0

def sql(query):
    result = subprocess.run(mysql + ['-e', query], capture_output=True, encoding='utf-8')
    assert result.returncode == 0, 'Disposable query failed'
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

def customer():
    email, password = secrets.token_hex(12) + '@example.test', secrets.token_urlsafe(20)
    salt = secrets.token_bytes(16)
    digest = hashlib.pbkdf2_hmac('sha256', password.encode(), salt, 100000)
    encoded = '100000:' + base64.b64encode(salt).decode() + ':' + base64.b64encode(digest).decode()
    sql("INSERT INTO accounts(email,display_name,role,password_hash) VALUES ('" + email + "','Notification fixture','CUSTOMER','" + encoded + "')")
    owner = int(sql("SELECT id FROM accounts WHERE email='" + email + "'"))
    owners.append(owner)
    browser = client()
    return owner, browser, login(browser, email, password), email, password

def feed(browser):
    status, body = request(browser, '/notifications')
    assert status == 200
    return json.loads(body)

def check(label, condition):
    global passed
    assert condition, label
    passed += 1
    print('PASS ' + label)

try:
    owner, buyer, token, email, password = customer()
    other_owner, other, other_token, _, _ = customer()
    manager = client()
    manager_token = login(manager, 'managerdemo', 'manager123')
    check('guest cannot load customer notifications', request(client(), '/notifications')[0] == 401)
    check('manager cannot load a customer notification feed', request(manager, '/notifications')[0] == 403)
    product, stock, sold = map(int, sql('SELECT id,stock,sales_count FROM products WHERE active=1 AND stock>0 ORDER BY id DESC LIMIT 1').split())
    assert request(buyer, '/products', dict(action='buy', id=product, quantity=1, csrfToken=token))[0] == 302
    checkout = request(buyer, '/checkout')[1]
    assert request(buyer, '/checkout', dict(csrfToken=token, requestKey=field(checkout, 'requestKey'), recipient='Notification fixture',
            phone='0900000000', address='Test address', paymentMethod='COD'))[0] == 302
    order = int(sql('SELECT id FROM orders WHERE customer_id=' + str(owner)))
    def manager_feed():
        status, body = request(manager, '/admin/notifications')
        assert status == 200
        return json.loads(body)
    manager_item = next(item for item in manager_feed()['items'] if item['orderId'] == order)
    check('manager receives the new order once', sql("SELECT COUNT(*) FROM manager_notifications WHERE order_id=" + str(order)) == '1')
    check('customer cannot read manager notifications', request(buyer, '/admin/notifications')[0] == 403)
    manager_mark = dict(action='read', id=manager_item['id'], csrfToken=manager_token)
    check('manager read requires CSRF', request(manager, '/admin/notifications', dict(manager_mark, csrfToken='bad'))[0] == 403)
    assert request(manager, '/admin/notifications', manager_mark)[0] == 200
    assert request(manager, '/admin/notifications', manager_mark)[0] == 200
    check('manager read survives reload and retry', not next(item for item in manager_feed()['items'] if item['id']==manager_item['id'])['unread'])
    second_id, second, _, second_email, second_password = customer()
    sql("UPDATE accounts SET role='ADMIN' WHERE id=" + str(second_id))
    second = client(); login(second, second_email, second_password)
    second_feed = json.loads(request(second, '/admin/notifications')[1])
    check('read state is independent for each manager', next(item for item in second_feed['items'] if item['id']==manager_item['id'])['unread'])
    initial = feed(buyer)
    check('placement creates one unread notification linked to the order', initial['unread'] == 1 and initial['items'][0]['orderId'] == order)
    first = initial['items'][0]['id']
    check('ownership ignores a forged customer query parameter', json.loads(request(other, '/notifications?customer_id=' + str(owner))[1])['items'] == [])
    assert request(other, '/notifications', dict(action='read', id=first, csrfToken=other_token))[0] == 200
    check('other customer cannot mark a notification as read', feed(buyer)['unread'] == 1)
    check('read requires CSRF', request(buyer, '/notifications', dict(action='read', id=first, csrfToken='bad'))[0] == 403)
    request(buyer, '/notifications?action=read&id=' + str(first))
    check('GET does not mark notifications read', feed(buyer)['unread'] == 1)
    confirm = dict(id=order, status='CONFIRMED', csrfToken=manager_token)
    assert request(manager, '/admin/orders', confirm)[0] == 302
    assert request(manager, '/admin/orders', confirm)[0] == 302
    check('confirmation and retry create exactly one notification', feed(buyer)['unread'] == 2
          and sql("SELECT COUNT(*) FROM order_notifications WHERE order_id=" + str(order) + " AND event_type='CONFIRMED'") == '1')
    mark = dict(action='read', id=first, csrfToken=token)
    assert request(buyer, '/notifications', mark)[0] == 200
    stamp = sql('SELECT read_at FROM order_notifications WHERE id=' + str(first))
    assert request(buyer, '/notifications', mark)[0] == 200
    check('individual read is persistent and idempotent', feed(buyer)['unread'] == 1 and sql('SELECT read_at FROM order_notifications WHERE id=' + str(first)) == stamp)
    fresh = client(); login(fresh, email, password)
    check('unread state survives a new login session', feed(fresh)['unread'] == 1 and any(not item['unread'] for item in feed(fresh)['items'] if item['id'] == first))
    through = feed(buyer)['items'][0]['id']
    assert request(buyer, '/notifications', dict(action='readAll', id=through, csrfToken=token))[0] == 200
    check('read all clears the known notifications', feed(buyer)['unread'] == 0)
    assert request(manager, '/admin/orders', dict(confirm, status='SHIPPING'))[0] == 302
    assert request(buyer, '/notifications', dict(action='readAll', id=through, csrfToken=token))[0] == 200
    check('read-all cursor does not clear a newer shipping notification', feed(buyer)['unread'] == 1)
    assert request(manager, '/admin/orders', dict(confirm, status='COMPLETED'))[0] == 302
    check('completion produces a notification', feed(buyer)['unread'] == 2)
    assert request(buyer, '/returns', dict(action='request', id=order, reason='Fixture speaker damaged', csrfToken=token))[0] == 302
    check('return request creates a manager notification', sql("SELECT COUNT(*) FROM manager_notifications WHERE order_id=" + str(order) + " AND event_type='RETURN_REQUESTED'") == '1')
    assert request(manager, '/admin/notifications', dict(action='readAll', id=manager_item['id'], csrfToken=manager_token))[0] == 200
    check('manager read-all preserves newer return notification', any(item['orderId']==order and item['unread'] for item in manager_feed()['items']))
    assert request(manager, '/admin/returns', dict(action='approve', id=order, response='Full refund confirmed', csrfToken=manager_token))[0] == 302
    check('refund produces one notification in the same workflow', sql("SELECT COUNT(*) FROM order_notifications WHERE order_id=" + str(order) + " AND event_type='RETURNED'") == '1')
    assert request(manager, '/admin/returns', dict(action='approve', id=order, response='Retry', csrfToken=manager_token))[0] == 302
    check('refund retry never duplicates the notification', feed(buyer)['unread'] == 3)
    rejected_key = str(uuid4())
    sql("INSERT INTO orders(customer_id,request_key,recipient,phone,address,status,total,payment_status,received_at) VALUES("
        + str(owner) + ",'" + rejected_key + "','Notification fixture','0900000000','Test','COMPLETED',1000,'PAID',CURRENT_TIMESTAMP)")
    rejected = int(sql("SELECT id FROM orders WHERE request_key='" + rejected_key + "'"))
    assert request(buyer, '/returns', dict(action='request', id=rejected, reason='Fixture request', csrfToken=token))[0] == 302
    assert request(manager, '/admin/returns', dict(action='reject', id=rejected, response='Please check the supplied order', csrfToken=manager_token))[0] == 302
    check('seller rejection produces a customer notification', sql("SELECT COUNT(*) FROM order_notifications WHERE order_id=" + str(rejected) + " AND event_type='RETURN_REJECTED'") == '1')
    count_before = sql('SELECT COUNT(*) FROM order_notifications WHERE customer_id=' + str(owner))
    for _ in range(2):
        result = subprocess.run(mysql, input=Path('sql/013-order-notifications.sql').read_bytes(), capture_output=True)
        assert result.returncode == 0
    check('migration reruns preserve read timestamps and do not duplicate notifications', sql('SELECT COUNT(*) FROM order_notifications WHERE customer_id=' + str(owner)) == count_before
          and sql('SELECT read_at FROM order_notifications WHERE id=' + str(first)) == stamp)
    sql("UPDATE orders SET status='CONFIRMED',payment_status='PAID' WHERE id=" + str(rejected))
    assert request(manager, '/admin/orders', dict(id=rejected, status='CANCELLED', note='Fixture unpaid customer cancellation', csrfToken=manager_token))[0] == 302
    check('paid cancellation notifies manager about pending refund', sql("SELECT COUNT(*) FROM manager_notifications WHERE order_id=" + str(rejected) + " AND event_type='REFUND_PENDING'") == '1')
    before_manager = sql('SELECT COUNT(*) FROM manager_notifications')
    for _ in range(2):
        assert subprocess.run(mysql, input=Path('sql/015-manager-notifications.sql').read_bytes(), capture_output=True).returncode == 0
    check('manager migration reruns preserve notifications and read state', before_manager == sql('SELECT COUNT(*) FROM manager_notifications') and not next(item for item in manager_feed()['items'] if item['id']==manager_item['id'])['unread'])
    for index in range(21):
        sql(f"INSERT INTO manager_notifications(order_id,event_type,title,body) VALUES({order},'PAGE_{index}','Paging fixture','Page body')")
    first_page = manager_feed()
    code, body = request(manager, '/admin/notifications?before='+str(first_page['items'][-1]['id']))
    older = json.loads(body)
    check('manager can load notification 21 without duplicate IDs', code==200 and len(first_page['items'])==20 and bool(older['items'])
          and not set(i['id'] for i in first_page['items']) & set(i['id'] for i in older['items']))
    oldest = older['items'][0]['id']
    assert request(manager, '/admin/notifications', dict(action='read',id=oldest,csrfToken=manager_token))[0]==200
    refreshed = json.loads(request(manager, '/admin/notifications?before='+str(first_page['items'][-1]['id']))[1])
    check('older notification can be marked read independently', not next(i for i in refreshed['items'] if i['id']==oldest)['unread'])
    check('invalid order search retains editable input', 'id="order-code"' in request(manager, '/admin/orders?id=TS-ABC')[1])
    print('RESULT ' + str(passed) + ' PASS, 0 FAIL')
finally:
    if owners:
        ids = ','.join(map(str, owners))
        sql('DELETE FROM order_items WHERE order_id IN(SELECT id FROM orders WHERE customer_id IN(' + ids + '))')
        sql('DELETE FROM orders WHERE customer_id IN(' + ids + ')')
        sql('DELETE FROM inventory_movements WHERE actor_id IN(' + ids + ')')
        sql('DELETE FROM accounts WHERE id IN(' + ids + ')')
    if product is not None:
        sql('UPDATE products SET stock=' + str(stock) + ',sales_count=' + str(sold) + ' WHERE id=' + str(product))
    print('RESTORED notification fixtures')
