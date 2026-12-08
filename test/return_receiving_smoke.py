"""Return receiving transaction, retries, damaged goods and edit-conflict preservation on the disposable DB."""
import concurrent.futures
import http.cookiejar
import json
import re
import subprocess
import urllib.request
import urllib.parse
import urllib.error
from html.parser import HTMLParser
from uuid import uuid4

BASE='http://127.0.0.1:18081/Webbanloa'
MYSQL=[r'C:\xampp\mysql\bin\mysql.exe','--no-defaults','--protocol=TCP','--host=127.0.0.1','--port=13316','--user=root','--default-character-set=utf8mb4','--batch','--skip-column-names','webloa_redesign_verify']
def sql(query):
    return subprocess.run(MYSQL,input=query.encode(),capture_output=True,check=True).stdout.decode().strip()
class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self,*args): return None
browser=urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()),NoRedirect())
def request(path,data=None):
    try: r=browser.open(BASE+path,None if data is None else urllib.parse.urlencode(data).encode(),timeout=15)
    except urllib.error.HTTPError as error: r=error
    return r.status,r.read().decode()
class Fields(HTMLParser):
    def __init__(self,html):
        super().__init__(); self.values={}; self.active=False; self.text=None; self.feed(html)
    def handle_starttag(self,tag,attrs):
        a=dict(attrs)
        if tag=='form': self.active='edit-form' in a.get('class','')
        if not self.active or not a.get('name'): return
        if tag=='input' and (a.get('type')!='checkbox' or 'checked' in a): self.values[a['name']]=a.get('value','')
        if tag=='textarea': self.text=a['name']; self.values[self.text]=''
    def handle_data(self,data):
        if self.text: self.values[self.text]+=data
    def handle_endtag(self,tag):
        if tag=='form': self.active=False
        if tag=='textarea': self.text=None

token=re.search(r'name="csrfToken" value="([^"]+)"',request('/login')[1])[1]
assert request('/login',dict(username='managerdemo',password='manager123',csrfToken=token))[0]==302
token=re.search(r'name="csrfToken" value="([^"]+)"',request('/admin/dashboard')[1])[1]
marker='receipt_'+uuid4().hex
owner=None; products=[]; trigger='receipt_'+uuid4().hex
try:
    owner=int(sql(f"INSERT INTO accounts(email,display_name,role,password_hash) VALUES('{marker}@example.test','Receipt fixture','CUSTOMER','disabled'); SELECT LAST_INSERT_ID()"))
    for qty in [2,1]:
        product=int(sql(f"INSERT INTO products(name,brand,category,price,power,image_url,stock,sales_count,active) SELECT '{marker}_{qty}',brand,category,price,power,image_url,8,{qty},1 FROM products ORDER BY id LIMIT 1; SELECT LAST_INSERT_ID()")); products.append(product)
        sql(f'INSERT INTO product_content(product_id,description,specs,gallery) SELECT {product},description,specs,gallery FROM product_content ORDER BY product_id LIMIT 1')
    order=int(sql(f"INSERT INTO orders(customer_id,request_key,recipient,phone,address,status,total,payment_status,received_at) VALUES({owner},UUID(),'Receipt fixture','0900000000','Test','COMPLETED',1000,'PAID',NOW()); SELECT LAST_INSERT_ID()"))
    for product,qty in zip(products,[2,1]): sql(f"INSERT INTO order_items(order_id,product_id,product_name,unit_price,quantity) VALUES({order},{product},'{marker}',100,{qty})")
    sql(f"INSERT INTO order_returns(order_id,reason) VALUES({order},'Damaged item fixture')")
    approve=dict(id=order,action='approve',response='Accepted fixture',csrfToken=token)
    assert request('/admin/returns',approve)[0]==302
    assert request('/admin/returns',approve)[0]==302
    assert sql(f'SELECT COUNT(*) FROM return_receipts WHERE order_id={order} AND received_at IS NULL')=='1'
    assert sql(f'SELECT stock FROM products WHERE id={products[0]}')=='8'
    assert sql(f'SELECT sales_count FROM products WHERE id={products[0]}')=='0'
    assert str(order) in request('/admin/orders?work=receiving')[1]
    before=json.loads(request('/admin/dashboard?summary=1')[1])
    body=request('/admin/orders?id='+str(order))[1]
    assert 'return-receiving' in body and 'restock_'+str(products[0]) in body
    receive=dict(id=order,action='receive',csrfToken=token,note='One damaged speaker',**{f'restock_{products[0]}':1,f'restock_{products[1]}':1})
    for bad in [dict(receive,**{f'restock_{products[0]}':3}),dict(receive,**{f'restock_{products[0]}':-1}),dict(receive,note='')]:
        assert request('/admin/returns',bad)[0]==302
        assert sql(f'SELECT stock FROM products WHERE id={products[0]}')=='8'
    assert request('/admin/returns',dict(receive,csrfToken='bad'))[0]==403
    sql(f"CREATE TRIGGER {trigger} BEFORE UPDATE ON return_receipt_items FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Receipt rollback fixture'")
    assert request('/admin/returns',receive)[0]==503
    assert sql(f'SELECT stock FROM products WHERE id={products[0]}')=='8'
    assert sql(f'SELECT COUNT(*) FROM return_receipts WHERE order_id={order} AND received_at IS NULL')=='1'
    sql(f'DROP TRIGGER {trigger}')
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
        assert all(status==302 for status,_ in pool.map(lambda _:request('/admin/returns',receive),range(4)))
    assert sql(f'SELECT stock FROM products WHERE id={products[0]}')=='9'
    assert sql(f'SELECT COUNT(*) FROM inventory_movements WHERE product_id IN({products[0]},{products[1]})')=='2'
    after=json.loads(request('/admin/dashboard?summary=1')[1]); assert after['receiving']==before['receiving']-1 and after['pending']==before['pending']-1
    assert sql(f'SELECT status FROM orders WHERE id={order}')=='RETURNED'
    print('PASS receive approval, validation, partial restock, transaction rollback and concurrent retries')
    form=Fields(request('/admin/products?id='+str(products[0]))[1]).values
    form.update(name='Preserved draft',description='Preserved long description',back='q=receipt&page=2')
    sql(f'UPDATE products SET stock=7,admin_version=admin_version+1 WHERE id={products[0]}')
    status,body=request('/admin/products',form); assert status==409 and 'Preserved draft' in body and 'Preserved long description' in body
    revised=Fields(body).values; assert revised['stock']=='7' and revised['originalStock']=='7'
    assert request('/admin/products',revised)[0]==302
    assert sql(f'SELECT stock FROM products WHERE id={products[0]}')=='7'
    assert sql(f'SELECT description FROM product_content WHERE product_id={products[0]}')=='Preserved long description'
    print('PASS concurrent inventory conflict preserves draft, fresh stock and retry saves')
    url='/admin/products?id='+str(products[0])
    first=Fields(request(url)[1]).values
    second=Fields(request(url)[1]).values
    first['price']='1250000'
    assert request('/admin/products',first)[0]==302
    second['description']='Independent description edit'
    status,body=request('/admin/products',second)
    assert status==409
    merged=Fields(body).values
    assert merged['price']=='1250000'
    assert merged['description']=='Independent description edit'
    assert request('/admin/products',merged)[0]==302
    a=Fields(request(url)[1]).values
    b=Fields(request(url)[1]).values
    a['price']='1500000'
    b['price']='1750000'
    assert request('/admin/products',a)[0]==302
    status,body=request('/admin/products',b)
    assert status==409 and 'name="resolve_price"' in body
    resolution=Fields(body).values
    assert request('/admin/products',resolution)[0]==400
    resolution['resolve_price']='current'
    assert request('/admin/products',resolution)[0]==302
    assert sql(f'SELECT price FROM products WHERE id={products[0]}')=='1500000'
    a=Fields(request(url)[1]).values
    b=Fields(request(url)[1]).values
    a['price']='1600000'
    b['price']='1800000'
    assert request('/admin/products',a)[0]==302
    status,body=request('/admin/products',b)
    resolution=Fields(body).values
    resolution['resolve_price']='mine'
    assert request('/admin/products',resolution)[0]==302
    assert sql(f'SELECT price FROM products WHERE id={products[0]}')=='1800000'
    print('PASS two-tab edits merge independent fields and require explicit conflict choices')
    bank=int(sql(f"INSERT INTO orders(customer_id,request_key,recipient,phone,address,status,total,payment_method,payment_status,payment_due_at) VALUES({owner},UUID(),'Bank fixture','0900000000','Test','CONFIRMED',1000,'BANK_TRANSFER','UNPAID',NOW()+INTERVAL 1 DAY); SELECT LAST_INSERT_ID()"))
    body=request('/admin/orders?work=unpaid')[1]; assert f'?id={bank}&amp;' in body and 'payment-waiting' in body
    assert request('/admin/orders',dict(id=bank,action='payment',csrfToken=token))[0]==302
    assert f'?id={bank}&amp;' not in request('/admin/orders?work=unpaid')[1]
    print('PASS bank waiting badge and filter clear after payment confirmation')
    assert subprocess.run(MYSQL,input=open('sql/016-return-receiving.sql','rb').read(),capture_output=True).returncode==0
    assert sql(f'SELECT COUNT(*) FROM return_receipts WHERE order_id={order} AND received_at IS NOT NULL')=='1'
    sql(f'DELETE FROM return_receipts WHERE order_id={order}')
    assert request('/admin/returns',receive)[0]==302
    assert sql(f'SELECT stock FROM products WHERE id={products[0]}')=='7'
    assert 'restock_'+str(products[0]) not in request('/admin/orders?id='+str(order))[1]
    print('PASS migration retry and legacy return require manual stock reconciliation')
finally:
    sql(f'DROP TRIGGER IF EXISTS {trigger}')
    if owner:
        sql(f'DELETE FROM order_items WHERE order_id IN(SELECT id FROM orders WHERE customer_id={owner}); DELETE FROM orders WHERE customer_id={owner}; DELETE FROM accounts WHERE id={owner}')
    if products:
        ids=','.join(map(str,products));sql(f'DELETE FROM inventory_movements WHERE product_id IN({ids}); DELETE FROM product_content WHERE product_id IN({ids}); DELETE FROM products WHERE id IN({ids})')
    print('RESTORED receiving fixtures')
