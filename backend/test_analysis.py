import json, urllib.request

# 第一步：创建问卷
payload = {
    'title': '社区养老服务需求调研',
    'description': '亲爱的邻居您好！请花3分钟填写这份问卷，感谢您的参与！',
    'status': 1,
    'questions': [
        {'type':'single','title':'您的年龄段是？','options':['60岁以下','60-65岁','66-70岁','71-75岁','76岁以上'],'sortOrder':0,'required':True},
        {'type':'single','title':'您目前的居住状态是？','options':['独居（子女不在身边）','与老伴同住','与子女同住','其他'],'sortOrder':1,'required':True},
        {'type':'multi','title':'您需要以下哪些养老服务？（可多选）','options':['社区食堂/助餐点','居家上门服务','医疗护理','慢病管理','出行陪护','文化娱乐','老年教育','紧急呼叫'],'sortOrder':2,'required':True},
        {'type':'rank','title':'请选出您最需要的三项服务（按重要程度排序）','options':['社区食堂/助餐点','居家上门服务','医疗护理','慢病管理','出行陪护','文化娱乐','老年教育','紧急呼叫'],'sortOrder':3,'required':True},
        {'type':'single','title':'您每月愿意为养老服务支付的预算是？','options':['暂不考虑付费','500元以下','500-1000元','1000-2000元','2000元以上'],'sortOrder':4,'required':True},
        {'type':'multi','title':'您希望服务的时间段是？（可多选）','options':['上午（8:00-12:00）','下午（14:00-18:00）','晚上（18:00-21:00）','全天'],'sortOrder':5,'required':False},
        {'type':'text','title':'您对社区养老服务还有什么建议或意见？','options':[],'sortOrder':6,'required':False}
    ]
}

body = json.dumps(payload).encode('utf-8')
req = urllib.request.Request('http://localhost:8080/api/surveys', data=body, headers={'Content-Type':'application/json'}, method='POST')
with urllib.request.urlopen(req) as resp:
    result = json.loads(resp.read().decode('utf-8'))
    survey_id = result['data']['id']
    print(f'Created survey id={survey_id}')

# 第二步：获取题目ID映射
req2 = urllib.request.Request(f'http://localhost:8080/api/surveys/{survey_id}')
with urllib.request.urlopen(req2) as resp:
    result = json.loads(resp.read().decode('utf-8'))
    d = result['data']
    questions_json = d.get('questions', [])
    print(f'Questions in survey:')
    for q in questions_json:
        print(f'  id={q.get("id")} sortOrder={q.get("sortOrder")} type={q["type"]}')

# 第三步：提交一份答案
answers_payload = {
    'surveyId': survey_id,
    'respondentId': 'test_u1',
    'community': '翠湖小区',
    'durationSeconds': 180,
    'answers': {
        '0': '60-65岁',
        '1': '独居（子女不在身边）',
        '2': ['社区食堂/助餐点', '医疗护理', '慢病管理'],
        '3': ['医疗护理', '社区食堂/助餐点', '慢病管理'],
        '4': '500-1000元',
        '5': ['下午（14:00-18:00）'],
        '6': '希望能增加上门送餐服务'
    }
}

body = json.dumps(answers_payload).encode('utf-8')
req3 = urllib.request.Request('http://localhost:8080/api/answers', data=body, headers={'Content-Type':'application/json'}, method='POST')
with urllib.request.urlopen(req3) as resp:
    result = json.loads(resp.read().decode('utf-8'))
    print(f'Answer submitted, id={result["data"]["id"]}')

# 第四步：提交更多答案
test_users = [
    ('test_u2', '翠湖小区', {'0':'66-70岁','1':'与老伴同住','2':['社区食堂/助餐点','文化娱乐','老年教育'],'3':['文化娱乐','社区食堂/助餐点','老年教育'],'4':'暂不考虑付费','5':['上午（8:00-12:00）','下午（14:00-18:00）']}),
    ('test_u3', '翠湖小区', {'0':'76岁以上','1':'与子女同住','2':['医疗护理','慢病管理','紧急呼叫','社区食堂/助餐点'],'3':['医疗护理','紧急呼叫','社区食堂/助餐点'],'4':'1000-2000元','5':['全天']}),
    ('test_u4', '锦绣花园', {'0':'71-75岁','1':'独居（子女不在身边）','2':['紧急呼叫','居家上门服务','医疗护理','出行陪护'],'3':['紧急呼叫','居家上门服务','医疗护理'],'4':'2000元以上','5':['全天']}),
    ('test_u5', '锦绣花园', {'0':'60-65岁','1':'与老伴同住','2':['文化娱乐','出行陪护','社区食堂/助餐点'],'3':['文化娱乐','社区食堂/助餐点','出行陪护'],'4':'500元以下','5':['下午（14:00-18:00）','晚上（18:00-21:00）']}),
    ('test_u6', '锦绣花园', {'0':'60岁以下','1':'其他','2':['老年教育','社区食堂/助餐点'],'3':['老年教育','社区食堂/助餐点'],'4':'暂不考虑付费','5':['晚上（18:00-21:00）']}),
]

for uid, community, ans in test_users:
    ap = {
        'surveyId': survey_id,
        'respondentId': uid,
        'community': community,
        'durationSeconds': 120,
        'answers': ans
    }
    body = json.dumps(ap).encode('utf-8')
    req = urllib.request.Request('http://localhost:8080/api/answers', data=body, headers={'Content-Type':'application/json'}, method='POST')
    with urllib.request.urlopen(req) as resp:
        r = json.loads(resp.read().decode('utf-8'))
        print(f'{uid} -> answerId={r["data"]["id"]}')

# 第五步：验证分析结果
req4 = urllib.request.Request(f'http://localhost:8080/api/analysis/{survey_id}')
with urllib.request.urlopen(req4) as resp:
    analysis = json.loads(resp.read().decode('utf-8'))
    print('\n=== 分析结果 ===')
    print(json.dumps(analysis, indent=2, ensure_ascii=False))
