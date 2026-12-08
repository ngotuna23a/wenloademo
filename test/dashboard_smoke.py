"""Dashboard reconciliation using isolated fixture rows in the verification database."""
import argparse
import http.cookiejar
import re
import subprocess
import secrets
from urllib.request import build_opener, HTTPCookieProcessor, Request
from urllib.parse import urlencode
from urllib.error import HTTPError
from account_smoke import NoRedirect, FormToken

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--mysql-bin", required=True)
    args = parser.parse_args()
    base = "http://127.0.0.1:18081/Webbanloa"
    client = build_opener(NoRedirect, HTTPCookieProcessor(http.cookiejar.CookieJar()))
    def request(route, fields=None):
        data = None if fields is None else urlencode(fields).encode()
        try: result = client.open(Request(base+route, data=data), timeout=15)
        except HTTPError as error: result = error
        with result: return result.status, result.read().decode()
    def token():
        status, page = request("/login")
        assert status == 200
        form = FormToken()
        form.feed(page)
        return form.value
    assert request("/admin/dashboard")[0] == 302
    assert request("/login", dict(username="customerdemo",password="customer123",csrfToken=token()))[0] == 302
    assert request("/admin/dashboard")[0] == 403
    form = FormToken()
    form.feed(request("/products")[1])
    assert request("/logout", dict(csrfToken=form.value))[0] == 302
    assert request("/login", dict(username="managerdemo",password="manager123",csrfToken=token()))[0] == 302
    mysql = [args.mysql_bin,"--no-defaults","--protocol=TCP","--host=127.0.0.1",
             "--port=13316","--user=root","--batch","--skip-column-names","webloa_redesign_verify"]
    def sql(query):
        return subprocess.run(mysql,input=query,text=True,capture_output=True,check=True).stdout.strip()
    marker = "DashboardFixture" + secrets.token_hex(6)
    customer = int(sql("INSERT INTO accounts(email,display_name,role,password_hash) VALUES "
                       + f"('{marker}@example.test','Dashboard tests','CUSTOMER','disabled'); SELECT LAST_INSERT_ID();"))
    product = None
    try:
        product = int(sql("INSERT INTO products(name,brand,category,price,power,image_url,stock) VALUES "
                          + f"('{marker}','Test','Test',123456,'N/A','images/product-1.webp',3); SELECT LAST_INSERT_ID();"))
        for state,total in [("PENDING",999999),("COMPLETED",246912),("CANCELLED",999999)]:
            order = int(sql("INSERT INTO orders(customer_id,request_key,recipient,phone,address,status,total) "
                            + f"VALUES({customer},UUID(),'Fixture','0900000000','Fixture','{state}',{total}); SELECT LAST_INSERT_ID();"))
            if state == "COMPLETED":
                sql(f"INSERT INTO order_items(order_id,product_id,product_name,unit_price,quantity) VALUES({order},{product},'{marker}',123456,2)")
        status, page = request("/admin/dashboard")
        assert status == 200 and marker in page and 'class="revenue-chart"' in page
        chart = re.search(r'<ul class="revenue-chart">(.*?)</ul>', page, re.S).group(1)
        assert chart.count('<li>') == 7
        sql("INSERT INTO orders(customer_id,request_key,recipient,phone,address,status,total,created_at) "
            + f"VALUES({customer},UUID(),'Fixture','0900000000','Fixture','COMPLETED',778899,CURRENT_DATE-INTERVAL 7 DAY)")
        status, page = request("/admin/dashboard")
        assert status == 200
        assert re.search(r'<ul class="revenue-chart">(.*?)</ul>', page, re.S).group(1) == chart
        metrics = {key:int(value) for key,value in re.findall(r'data-metric="([^"]+)" data-value="(\d+)"', page)}
        query = ("SELECT (SELECT COUNT(*) FROM orders WHERE status='PENDING' OR payment_status='REFUND_PENDING' OR EXISTS "
                 "(SELECT 1 FROM order_returns r WHERE r.order_id=orders.id AND r.status='REQUESTED') OR EXISTS "
                 "(SELECT 1 FROM return_receipts rr WHERE rr.order_id=orders.id AND rr.received_at IS NULL)),"
                 "(SELECT COALESCE(SUM(total),0) FROM orders WHERE status='COMPLETED'),"
                 "(SELECT COUNT(*) FROM products WHERE active=TRUE AND stock BETWEEN 1 AND 9),"
                 "(SELECT COUNT(*) FROM products WHERE active=TRUE)")
        result = subprocess.run([args.mysql_bin,"--no-defaults","--protocol=TCP","--host=127.0.0.1",
                                 "--port=13316","--user=root","--batch","--skip-column-names",
                                 "webloa_redesign_verify","-e",query], capture_output=True,text=True,check=True)
        assert list(map(int,result.stdout.strip().split())) == [metrics[k] for k in ["pending","revenue","low","active"]]
        assert request("/admin/stock")[0] == 200
        assert request("/admin/stock?page=-1")[0] == 400
        for route in ["/admin/orders?status=PENDING","/admin/orders?status=COMPLETED",
                      "/admin/products?state=active&stock=low","/admin/products?state=active"]:
            assert request(route)[0] == 200, route
        print("PASS dashboard metrics reconcile with database, permissions, ledger and actionable links")

    finally:
        sql(f"DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE customer_id={customer}); DELETE FROM orders WHERE customer_id={customer}; DELETE FROM accounts WHERE id={customer}")
        if product is not None: sql(f"DELETE FROM products WHERE id={product}")

if __name__ == "__main__": main()
