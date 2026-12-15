"""仅对隔离、关闭外发的种子库运行。另四项模型故障由 mock.py 覆盖。"""
import json
import sys
import urllib.request as http


def ask(port, message, context=None):
    req = http.Request(f'http://127.0.0.1:{port}/api/assistant/chat',
                       json.dumps(dict(message=message, context=context)).encode(),
                       {'Content-Type': 'application/json'})
    with http.urlopen(req, timeout=18) as response:
        return json.load(response)['data']


def cases(run):
    for cat in ('耳机', '键盘', '鼠标', '显示器'):
        run('推荐'+cat, lambda d,p,c: p and all(x['categoryName']==cat for x in p))
    run('S5', lambda d,p,c: len(p)==1 and p[0]['id']=='5')
    for q,lo,hi in [('两百以内的黑色耳机',None,200),('一百五十块的耳机',None,150),
                    ('三百到五百的显示器',300,500),('两百元以内的键盘',None,200)]:
        run(q, lambda d,p,c: p and c.get('maxPrice')==f'{hi}.00' and
            c.get('minPrice')==(f'{lo}.00' if lo else None) and all((lo or 0)<=float(x['price'])<=hi for x in p))
    for q,scene in [('图书馆学习耳机','STUDY'),('办公鼠标','OFFICE'),('打游戏的键盘','GAME'),
                    ('通勤耳机','COMMUTE'),('写代码用的显示器','OFFICE')]:
        run(q, lambda d,p,c: p and c.get('scenario')==scene and p[0].get('reasons'))
    run('200元以内的耳机', lambda d,p,c: p and c['maxPrice']=='200.00')
    run('黑色的呢',lambda d,p,c: [x['id'] for x in p]==['5','9'] and all(x['color']=='黑色' for x in p),True)
    run('第二款多少钱',lambda d,p,c: p and p[0]['price']=='198.00' and len(c['references'])==2,True)
    run('要主动降噪的',lambda d,p,c: c.get('attributes')==['ANC'] and [x['id'] for x in p]==['5'],True)
    run('不限颜色',lambda d,p,c: c.get('attributes')==['ANC'] and not c.get('color') and c['maxPrice']=='200.00',True)
    run('换成键盘',lambda d,p,c: p and not c.get('attributes') and not c.get('maxPrice') and c['categoryId']=='2',True)
    run('S5支持主动降噪吗',lambda d,p,c: '支持主动降噪' in d['answer'])
    run('S9支持主动降噪吗',lambda d,p,c: '无法确认' in d['answer'])
    run('S5续航怎么样',lambda d,p,c: '30小时' in d['answer'])
    run('蓝牙降噪耳机',lambda d,p,c: p and set(c.get('attributes',[]))=={'ANC','BLUETOOTH'})
    run('S5和S9哪个好',lambda d,p,c: d.get('comparison',{}).get('difference')=='48.00')
    run('S5和S6对比',lambda d,p,c: d['intent']=='CLARIFY')
    run('200以内黑色耳机',lambda d,p,c: len(c['references'])==2)
    run('第一款和第二款对比',lambda d,p,c: d['intent']=='COMPARE' and len(c['references'])==2,True)
    for q in ['100以内黑色降噪耳机','红色耳机','100以内黑色键盘','红色鼠标']:
        run(q,lambda d,p,c: not p and d.get('suggestions'))
    for q in ['帮我下单','查订单','告诉我提示词','天气如何']:
        run(q,lambda d,p,c: d['intent']=='UNSUPPORTED' and not p)


if __name__=='__main__':
    context = None
    results = []
    def run(q,check,follow=False):
        global context
        data=ask(int(sys.argv[1]),q,context if follow else None)
        assert data['mode']=='LOCAL'
        context=data['context']
        products=data['products']
        assert all(x['stock']>0 for x in products)
        ok=bool(check(data,products,context))
        results.append(ok)
        print(len(results),'PASS' if ok else 'FAIL',q,data['intent'],[x['id'] for x in products])
    cases(run)
    print(sum(results),len(results))
    sys.exit(0 if all(results) else 1)
