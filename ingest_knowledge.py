import requests
import json
import os

# Configuration
API_URL = "http://localhost:8080/api/admin/ingest"
TOKEN = "eyJhbGciOiJIUzM4NCJ9.eyJzdWIiOiJ0ZXN0QHRlc3QuY29tIiwiaWF0IjoxNzc5MzExMTY0LCJleHAiOjE3NzkzOTc1NjR9.RcsZtnQY6sIjQmva9waU0a3TrRKJz9QfuyE0K7vttY46L0U_zbTKhPZc_TVN0GZc" # Replace if your token expires

headers = {
    "Authorization": f"Bearer {TOKEN}",
    "Content-Type": "application/json"
}

def ingest_file(filepath):
    with open(filepath, 'r', encoding='utf-8') as f:
        content = f.read()
        
    # Split by "Title:" to get individual documents
    sections = content.split("Title:")
    
    for section in sections:
        if not section.strip():
            continue
            
        # Extract title and content
        lines = section.strip().split('\n')
        title = lines[0].strip()
        
        # Find where "Content:" starts
        content_lines = []
        started = False
        for line in lines[1:]:
            if line.startswith("Content:"):
                started = True
                continue
            if started:
                content_lines.append(line)
                
        document_content = "\n".join(content_lines).strip()
        
        if title and document_content:
            print(f"Ingesting: {title}")
            payload = {
                "title": title,
                "content": document_content
            }
            
            try:
                response = requests.post(API_URL, json=payload, headers=headers)
                if response.status_code == 200:
                    print(f"  ✓ Success")
                else:
                    print(f"  ✗ Failed: {response.status_code} - {response.text}")
            except Exception as e:
                print(f"  ✗ Error: {e}")

if __name__ == "__main__":
    ingest_file("shobhit_university_knowledge.txt")
    print("\nIngestion complete!")
