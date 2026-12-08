"""Exercise private guest chat, admin replies, CSRF and idempotent retries.

Run only against the disposable verification database. Creates one guest conversation.
"""
import argparse
import http.cookiejar
import json
import re
import subprocess
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid


class Client:
    def __init__(self, base):
        self.base = base
        self.http = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))

    def request(self, path, fields=None):
        data = None if fields is None else urllib.parse.urlencode(fields).encode()
        try:
            with self.http.open(self.base + path, data) as response:
                return response.status, response.read().decode()
        except urllib.error.HTTPError as error:
            return error.code, error.read().decode()

    def token(self, path="/products"):
        status, body = self.request(path)
        assert status == 200
        return re.search(r'(?:name="csrfToken" value|data-csrf)="([^"]+)"', body).group(1)


parser = argparse.ArgumentParser()
parser.add_argument("--url", required=True)
parser.add_argument("--disposable-db", action="store_true", required=True)
args = parser.parse_args()
if args.url.rstrip('/') != 'http://127.0.0.1:18081/Webbanloa':
    raise SystemExit('Use the disposable shop on port 18081')
guest, other, manager = (Client(args.url.rstrip("/")) for _ in range(3))
token = guest.token()
assert json.loads(guest.request('/support?summary=1')[1]) == {'unread': 0}
assert json.loads(guest.request("/support")[1])["messages"] == []
key = str(uuid.uuid4())
payload = '<script>alert("chat")</script>\nTư vấn loa giúp tôi 😀'
fields = dict(action="send", requestKey=key, body=payload, csrfToken=token)
assert guest.request("/support", {**fields, "csrfToken": "invalid"})[0] == 403
assert guest.request("/support", fields)[0] == 200
history = json.loads(guest.request("/support")[1])
conversation = history["conversation"]
assert len(history["messages"]) == 1 and history["messages"][0]["body"] == payload
time.sleep(0.6)
assert guest.request("/support", fields)[0] == 200
assert len(json.loads(guest.request("/support")[1])["messages"]) == 1
other.token()
assert json.loads(other.request(f"/support?conversation={conversation}")[1])["messages"] == []
status, login_page = guest.request(f"/admin/chat?format=json&conversation={conversation}")
assert status == 200 and 'name="password"' in login_page and payload not in login_page
login_token = manager.token("/login")
assert manager.request("/login", dict(csrfToken=login_token, username="managerdemo", password="manager123"))[0] == 200
manager_token = manager.token("/admin/chat")
assert str(conversation) in manager.request("/admin/chat")[1]
assert manager.request("/support")[0] == 403
path = f"/admin/chat?format=json&conversation={conversation}"
assert json.loads(manager.request(path)[1])["unread"] == 1
assert manager.request(path, dict(action="read", through=history["messages"][-1]["id"], csrfToken=manager_token))[0] == 200
assert json.loads(manager.request(path)[1])["unread"] == 0
assert manager.request(path, dict(action="send", body="Chào bạn, cửa hàng đã nhận tin nhắn.", requestKey=str(uuid.uuid4()), csrfToken=manager_token))[0] == 200
history = json.loads(guest.request("/support")[1])
assert len(history["messages"]) == 2 and history["unread"] == 1
assert json.loads(guest.request('/support?summary=1')[1]) == {'unread': 1}
assert json.loads(guest.request('/support?summary=1')[1]) == {'unread': 1}
assert json.loads(other.request(f'/support?summary=1&conversation={conversation}')[1]) == {'unread': 0}
assert history["messages"][-1]["role"] == "ADMIN"
assert guest.request("/support", dict(action="read", through=history["messages"][-1]["id"], csrfToken=token))[0] == 200
assert json.loads(guest.request("/support")[1])["unread"] == 0
assert json.loads(guest.request('/support?summary=1')[1]) == {'unread': 0}
assert json.loads(other.request("/support")[1])["messages"] == []
assert manager.request("/admin/chat?format=json&conversation=9223372036854775807")[0] == 404
assert manager.request("/admin/chat?page=9223372036854775807")[0] == 400
subprocess.run([r'C:\xampp\mysql\bin\mysql.exe', '--no-defaults', '--protocol=TCP', '--host=127.0.0.1',
                '--port=13316', '--user=root', 'webloa_redesign_verify', '-e',
                'DELETE FROM support_conversations WHERE id=' + str(conversation) + ' AND customer_id IS NULL'], check=True)
print("SUPPORT_CHAT_SMOKE_PASS")
