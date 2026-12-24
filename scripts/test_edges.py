# -*- coding: utf-8 -*-
"""Edge-case checks: permissions, category CRUD, concurrent accept, idempotency, disable account."""
import json
import threading
import urllib.error
import urllib.request
from datetime import date, timedelta

BASE = "http://127.0.0.1:8081/api"


def raw(method, path, token=None, body=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(BASE + path, data=data, method=method,
                                 headers={"Content-Type": "application/json"})
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=15) as resp:
            return resp.status, json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        return e.code, json.loads(e.read().decode("utf-8"))


def ok(method, path, token=None, body=None):
    status, payload = raw(method, path, token, body)
    if status != 200 or payload.get("code") != 0:
        raise AssertionError(f"{method} {path} -> {status} {payload}")
    return payload.get("data")


def login(username, password):
    return ok("POST", "/auth/login", body={"username": username, "password": password})


user = login("user", "user123")
user2 = login("user2", "user123")
recycler = login("recycler", "recycler123")
recycler2 = login("recycler2", "recycler123")
admin = login("admin", "admin123")

# 1. permissions
status, payload = raw("GET", "/admin/stats/overview", user["token"])
assert status == 403 and payload["code"] == 40301, (status, payload)
status, payload = raw("POST", "/orders", recycler["token"], {
    "addressId": 1,
    "appointmentDate": (date.today() + timedelta(days=1)).isoformat(),
    "timeSlot": "14:00-18:00",
    "items": [{"itemId": 1, "estimatedWeight": 1.0}]
})
assert status == 403, (status, payload)
print("permissions OK")

# 2. category CRUD + referential guard
cat = ok("POST", "/admin/categories", admin["token"], {
    "code": "TEST_TMP", "name": "临时分类", "color": "#123456",
    "pointsPerKg": 1.0, "description": "自动化测试", "sort": 99
})
cat = ok("PUT", f"/admin/categories/{cat['id']}", admin["token"], {
    "code": "TEST_TMP", "name": "临时分类改", "color": "#654321",
    "pointsPerKg": 2.0, "description": "自动化测试", "sort": 99
})
item = ok("POST", "/admin/items", admin["token"], {
    "categoryId": cat["id"], "name": "测试条目", "alias": "测试", "tips": "测试提示", "status": 1
})
status, payload = raw("DELETE", f"/admin/categories/{cat['id']}", admin["token"])
assert status == 400, (status, payload)
ok("DELETE", f"/admin/items/{item['id']}", admin["token"])
ok("DELETE", f"/admin/categories/{cat['id']}", admin["token"])
print("category CRUD + guard OK")

# 3. concurrent accept: exactly one succeeds
items = ok("GET", "/items")
addresses = ok("GET", "/addresses", user["token"])
recyclable = next(i for i in items if i["categoryName"] == "可回收物")
order = ok("POST", "/orders", user["token"], {
    "addressId": addresses[0]["id"],
    "appointmentDate": (date.today() + timedelta(days=1)).isoformat(),
    "timeSlot": "14:00-18:00",
    "remark": "concurrency test",
    "items": [{"itemId": recyclable["id"], "estimatedWeight": 2.0}]
})
results = []


def accept(token):
    results.append(raw("POST", f"/orders/{order['id']}/accept", token))


threads = [threading.Thread(target=accept, args=(r["token"],)) for r in (recycler, recycler2)]
for t in threads:
    t.start()
for t in threads:
    t.join()
success = [r for r in results if r[0] == 200]
conflict = [r for r in results if r[0] == 409]
assert len(success) == 1 and len(conflict) == 1, results
winner = recycler if success[0][1]["data"]["recyclerName"] == recycler["user"]["nickname"] else recycler2
print("concurrent accept OK: one success, one 409")

ok("POST", f"/orders/{order['id']}/arrive", winner["token"])
detail = ok("GET", f"/orders/{order['id']}", winner["token"])
before = ok("GET", "/points/account", user["token"])
body = {"items": [{"orderItemId": i["id"], "actualWeight": 2.0} for i in detail["items"]]}
completed = ok("POST", f"/orders/{order['id']}/complete", winner["token"], body)
after = ok("GET", "/points/account", user["token"])
assert after["balance"] == before["balance"] + completed["pointsAwarded"]
status, payload = raw("POST", f"/orders/{order['id']}/complete", winner["token"], body)
assert status == 409, (status, payload)
after2 = ok("GET", "/points/account", user["token"])
assert after2["balance"] == after["balance"], (after, after2)
print("complete idempotency OK, points += ", completed["pointsAwarded"])

# 4. disable / enable a user
ok("PUT", f"/admin/users/{user2['user']['id']}/status", admin["token"], {"status": 0})
status, payload = raw("POST", "/auth/login", body={"username": "user2", "password": "user123"})
assert status == 401, (status, payload)
ok("PUT", f"/admin/users/{user2['user']['id']}/status", admin["token"], {"status": 1})
login("user2", "user123")
print("disable/enable account OK")

print("ALL EDGE CHECKS PASSED")
