import urllib.request
import json

try:
    req = urllib.request.Request("http://localhost:8080/api/auth/login", data=json.dumps({"email":"test@test.com", "password":"password123"}).encode('utf-8'), headers={'Content-Type': 'application/json'})
    try:
        resp = urllib.request.urlopen(req)
        print(resp.read().decode('utf-8'))
    except urllib.error.HTTPError as e:
        print("LOGIN ERROR:", e.code, e.read().decode('utf-8'))
except Exception as e:
    print("FATAL:", e)
