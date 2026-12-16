"""仅在本机启动 18096 本地计数、18097 Redis 故障实例后运行。"""
import http.server
import threading
import json
import urllib.request
import urllib.error
import orders

class Counter(http.server.BaseHTTPRequestHandler):
    calls=0
    def do_POST(self):
        Counter.calls+=1
        self.send_response(500)
        self.end_headers()
    def log_message(self,*args):
        pass

def post(port,path,token=None):
    request=urllib.request.Request(f'http://127.0.0.1:{port}/api/'+path,
        data=json.dumps(dict(message='订单状态' if token else '耳机')).encode(),
        headers={'Content-Type':'application/json'})
    if token:
        request.add_header('Authorization','Bearer '+token)
    try:
        result=urllib.request.build_opener(urllib.request.ProxyHandler({})).open(request,timeout=12)
    except urllib.error.HTTPError as e:
        result=e
    return json.load(result)

with http.server.HTTPServer(('127.0.0.1',18991),Counter) as server:
    threading.Thread(target=server.serve_forever,daemon=True).start()
    user=orders.account()[1]
    sku=orders.sql("SELECT s.id FROM product_sku s JOIN product p ON p.id=s.product_id WHERE s.active AND s.stock>10 AND p.status='ON_SALE' AND NOT p.deleted ORDER BY s.stock DESC LIMIT 1")
    oid=orders.call('orders',orders.submit(orders.direct(sku),user),user)['id']
    try:
        path='support/orders/'+oid+'/ask'
        assert post(18096,path,user)['data']['order']['status']=='PENDING_PAYMENT'
        assert post(18096,'support/faq')['data']['mode']=='LOCAL'
        failed=post(18097,path,user)
        assert failed['code']==50001 and failed['data'] is None
        assert Counter.calls==0
        assert post(18096,'assistant/chat')['code']==0 and Counter.calls>0
        print('order + FAQ upstream 0, auth failure 50001, guide local control',Counter.calls)
    finally:
        orders.call('orders/'+oid+'/cancel',token=user,method='POST')
        server.shutdown()
