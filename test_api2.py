import urllib.request
import json
import random
import time

email = f"test{random.randint(1,10000)}@test.com"
try:
    print(f"Registering {email}...")
    req = urllib.request.Request("http://localhost:8080/api/auth/register", data=json.dumps({"email":email, "password":"password123"}).encode('utf-8'), headers={'Content-Type': 'application/json'})
    resp = urllib.request.urlopen(req)
    
    print("Logging in...")
    req_login = urllib.request.Request("http://localhost:8080/api/auth/login", data=json.dumps({"email":email, "password":"password123"}).encode('utf-8'), headers={'Content-Type': 'application/json'})
    resp_login = urllib.request.urlopen(req_login)
    data = json.loads(resp_login.read().decode('utf-8'))
    token = data['token']
    
    print("Sending chat message...")
    req_chat = urllib.request.Request("http://localhost:8080/api/chat", data=json.dumps({"message":"hello"}).encode('utf-8'), headers={'Content-Type': 'application/json', 'Authorization': f'Bearer {token}'})
    resp_chat = urllib.request.urlopen(req_chat)
    jobId = json.loads(resp_chat.read().decode('utf-8'))['jobId']
    print("Got jobId:", jobId)
    
    print("Polling status...")
    while True:
        req_status = urllib.request.Request(f"http://localhost:8080/api/chat/status/{jobId}", headers={'Authorization': f'Bearer {token}'})
        try:
            resp_status = urllib.request.urlopen(req_status)
            status_data = json.loads(resp_status.read().decode('utf-8'))
            print("Status:", status_data['status'])
            if status_data['status'] == 'DONE':
                print("Response:", status_data['response'])
                break
            elif status_data['status'] == 'ERROR':
                print("Error details:", status_data['error'])
                break
        except urllib.error.HTTPError as e:
            print("POLL ERROR:", e.code, e.read().decode('utf-8'))
            break
        time.sleep(2)
        
except Exception as e:
    print("FATAL:", e)
