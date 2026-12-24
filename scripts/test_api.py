# -*- coding: utf-8 -*-
"""GreenLoop API smoke test (standard library only)."""
import json
import urllib.error
import urllib.request
from datetime import date, timedelta

BASE = "http://127.0.0.1:8081/api"


def call(method, path, token=None, body=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(BASE + path, data=data, method=method,
                                 headers={"Content-Type": "application/json"})
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            payload = json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        print("HTTP", e.code, e.read().decode("utf-8", "replace"))
        raise
    if payload.get("code") != 0:
        raise AssertionError(payload)
    return payload.get("data")


def login(username, password):
    return call("POST", "/auth/login", body={"username": username, "password": password})


user = login("user", "user123")
recycler = login("recycler", "recycler123")
admin = login("admin", "admin123")
print("login ok:", user["user"]["nickname"], recycler["user"]["nickname"], admin["user"]["nickname"])

categories = call("GET", "/categories")
items = call("GET", "/items")
addresses = call("GET", "/addresses", user["token"])
assert categories and items and addresses
recyclable = [i for i in items if i["categoryName"] == "可回收物"]
assert len(recyclable) >= 2, "need at least two recyclable items"
print("catalog:", len(categories), "categories,", len(items), "items,", len(addresses), "addresses")

before_points = call("GET", "/points/account", user["token"])
print("points before:", before_points["balance"])

body = {
    "addressId": addresses[0]["id"],
    "appointmentDate": (date.today() + timedelta(days=1)).isoformat(),
    "timeSlot": "14:00-18:00",
    "remark": "API smoke test",
    "items": [
        {"itemId": recyclable[0]["id"], "estimatedWeight": 2.0},
        {"itemId": recyclable[1]["id"], "estimatedWeight": 1.0},
    ],
}
order = call("POST", "/orders", user["token"], body)
print("created:", order["orderNo"], order["status"])

pending = call("GET", "/recycler/pending", recycler["token"])
assert any(o["id"] == order["id"] for o in pending), "new order not in pending list"
accepted = call("POST", f"/orders/{order['id']}/accept", recycler["token"])
print("accepted:", accepted["status"], accepted["recyclerName"])
in_progress = call("POST", f"/orders/{order['id']}/arrive", recycler["token"])
print("arrived:", in_progress["status"])
detail = call("GET", f"/orders/{order['id']}", recycler["token"])
weights = [{"orderItemId": i["id"], "actualWeight": 2.0 if idx == 0 else 1.5}
           for idx, i in enumerate(detail["items"])]
completed = call("POST", f"/orders/{order['id']}/complete", recycler["token"], {"items": weights})
print("completed:", completed["status"], "points:", completed["pointsAwarded"], "weight:", completed["actualWeight"])
after_points = call("GET", "/points/account", user["token"])
print("points after:", after_points["balance"])
assert after_points["balance"] == before_points["balance"] + completed["pointsAwarded"]
assert completed["status"] == "COMPLETED"

products = call("GET", "/mall/products")
product = next(p for p in products if p["stock"] > 0 and p["pointsPrice"] <= after_points["balance"])
mall = call("POST", "/mall/orders", user["token"], {
    "productId": product["id"], "quantity": 1,
    "receiverName": "小林", "receiverPhone": "13800000001",
    "addressDetail": "上海市浦东新区绿苑小区 3 号楼 502",
})
print("redeemed:", mall["orderNo"], mall["productName"], mall["pointsCost"])
account = call("GET", "/points/account", user["token"])
assert account["balance"] == after_points["balance"] - product["pointsPrice"]

overview = call("GET", "/admin/stats/overview", admin["token"])
print("admin overview:", overview)
msgs = call("GET", "/messages", user["token"])
print("messages:", len(msgs))
print("ALL API CHECKS PASSED")
