import json, urllib.request

req = urllib.request.Request('http://localhost:8080/api/surveys/1')
with urllib.request.urlopen(req) as resp:
    result = json.loads(resp.read().decode('utf-8'))
    print(json.dumps(result, indent=2, ensure_ascii=False)[:2000])
