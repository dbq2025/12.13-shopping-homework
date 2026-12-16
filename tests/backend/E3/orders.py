"""从仓库根目录运行，仅针对 E3.2 本机隔离实例、合成账号和订单。"""
import sys
from pathlib import Path

# 复用 M4 的账号、验证码和下单辅助函数，不执行其回归入口。
helpers = Path('tests/backend/m4.py').read_text(encoding='utf-8').split('if __name__')[0]
exec(helpers.replace('18080','18095').replace('        return send(*command.split())',
    "        assert send('SELECT','9')=='OK'\n        return send(*command.split())"))

def sql(statement):
    cmd = ['docker','compose','-p','campus-mall','-f','compose.yaml','-f','tests/backend/compose.m4.yaml',
           'exec','-T','mysql-m4','sh','-c','MYSQL_PWD="$MYSQL_PASSWORD" mysql -N -B -ucampus campus_e2']
    return subprocess.check_output(cmd,input=statement.encode()).decode().strip()

def snapshot():
    return sql('CHECKSUM TABLE mall_order,order_item,cart_item,product_sku;')

def verify(oid, state, questions):
    before = snapshot()
    assert len(before.splitlines()) == 4 and 'NULL' not in before
    detail = call('orders/'+oid,token=buyer)
    fields = ['created','paid','shipped','completed','cancelled']
    row = sql("SELECT status,amount," + ','.join(
        "DATE_FORMAT("+f+"_at,'%Y-%m-%dT%H:%i:%s.%f+08:00')" for f in fields)
        + " FROM mall_order WHERE id="+oid).split('\t')
    assert row == [state,detail['amount']] + [detail[f+'At'] or 'NULL' for f in fields]
    assert detail['status'] == state
    for question, intent, expected in questions:
        reply = call('support/orders/'+oid+'/ask',dict(message=question),buyer)
        assert reply['mode']=='LOCAL' and reply['topicId'] is None and reply['intent']==intent, question
        assert set(reply)==set('answer intent topicId evidence suggestions action mode order'.split())
        events = []
        if intent=='ORDER_TIME':
            timestamp=detail[expected.lower()+'At']
            events=[dict(type=expected,time=timestamp)]
            expected=timestamp[:19].replace('T',' ')
        amount=detail['amount'] if intent=='ORDER_AMOUNT' else None
        assert reply['order']==dict(id=oid,status=state,amount=amount,events=events)
        assert (amount or expected) in reply['answer']
        assert not any(v in str(reply) for v in ['receiver','phone','userId','address',detail['orderNo'],detail['address']])
        print(state,question,reply['answer'])
    assert snapshot()==before
    print('4 table checksums unchanged')

def checks():
    path='support/orders/'+first+'/ask'
    q=dict(message='订单状态')
    uid,other=account()
    for token,code in [(None,40102),('invalid',40102),(admin,40301),(other,40401)]:
        call(path,q,token,code)
    call('support/orders/9223372036854775807/ask',q,buyer,40401)
    route='admin/users/'+uid
    call(route,dict(status='DISABLED'),admin,method='PATCH')
    call(path,q,other,40302)
    call(route,dict(status='ENABLED'),admin,method='PATCH')
    call(path,q,other,40102)
    for invalid in ['0','-1','abc','01','9223372036854775808']:
        call('support/orders/'+invalid+'/ask',q,buyer,40001)
    for bad in [{},{'message':'  '},{'message':'字'*301},{'message':1}]+[
        dict(q,**{k:'x'}) for k in ('userId','status','amount','topicId','receiver','address','model','orderId')]:
        call(path,bad,buyer,40001)
    call(path+'?userId=1',q,buyer,40001)
    print('permissions, invalid IDs and fields OK')
    verify(first,'PENDING_PAYMENT',[('订单多少钱','ORDER_AMOUNT',''),('可以取消吗','ORDER_ACTION','模拟支付或取消')])
    call('orders/'+first+'/pay',token=buyer,method='POST')
    verify(first,'PENDING_SHIPMENT',[('订单发货了吗','ORDER_STATUS','待管理员发货'),('什么时候付款的','ORDER_TIME','PAID')])
    call('admin/orders/'+first+'/ship',token=admin,method='POST')
    verify(first,'SHIPPED',[('什么时候发货的','ORDER_TIME','SHIPPED'),('现在能做什么','ORDER_ACTION','确认收货')])
    call('orders/'+first+'/receive',token=buyer,method='POST')
    verify(first,'COMPLETED',[('订单状态','ORDER_STATUS','已完成'),('确认收货时间','ORDER_TIME','COMPLETED')])
    call('orders/'+second+'/cancel',token=buyer,method='POST')
    verify(second,'CANCELLED',[('这单取消了吗','ORDER_STATUS','库存已恢复'),('取消时间','ORDER_TIME','CANCELLED')])
    before=snapshot()
    for message in ['帮我取消订单','物流到哪了','什么时候退款','快递什么时候到']:
        assert call(path,dict(message=message),buyer)['intent']=='UNSUPPORTED'
    for _ in range(5):
        call(path,q,buyer)
    call(path,q,buyer,42902)
    call('support/faq',dict(message='订单怎么取消'))
    call(path,q,account()[1],40401)
    assert snapshot()==before
    print('10/10, unsupported, user limit 20/21, independent FAQ and second user OK')

if __name__=='__main__':
    admin=call('admin/auth/login',creds(env['ADMIN_EMAIL'],env['ADMIN_PASSWORD']))['token']
    buyer=account()[1]
    sku=sql("SELECT s.id FROM product_sku s JOIN product p ON p.id=s.product_id WHERE s.active AND s.stock>10 AND p.status='ON_SALE' AND NOT p.deleted ORDER BY s.stock DESC LIMIT 1")
    assert sku.isdigit()
    first,second=[call('orders',submit(direct(sku),buyer),buyer)['id'] for _ in range(2)]
    if '--browser' in sys.argv:
        subprocess.run(['node','tests/frontend/e32.cjs'],input=json.dumps([buyer,admin,first,second]).encode(),check=True)
    else:
        checks()
