import socket, json, urllib.request as u, urllib.error, base64, secrets, time
from pathlib import Path
import uuid, re, subprocess, concurrent.futures, threading
env=dict(line.split('=',1) for line in Path('.env').read_text(encoding='utf-8-sig').splitlines() if '=' in line)
seen=set()
def redis(command):
    with socket.create_connection(('127.0.0.1',26379),3) as s:
        f=s.makefile('rb')
        def send(*args):
            data=b'*%d\r\n'%len(args)
            for a in args:
                b=a.encode()
                data+=b'$%d\r\n'%len(b)+b+b'\r\n'
            s.sendall(data)
            r=f.readline().strip()
            if r.startswith(b'$'):
                return None if r==b'$-1' else f.readline().strip().decode()
            return r[1:].decode()
        assert send('AUTH',env['REDIS_PASSWORD'])=='OK'
        return send(*command.split())
def call(path,body=None,token=None,code=0,method=None):
    req=u.Request('http://127.0.0.1:18080/api/'+path,headers={'Content-Type':'application/json'},method=method)
    if token:req.add_header('Authorization','Bearer '+token)
    if body is not None:req.data=json.dumps(body).encode()
    try:r=u.build_opener(u.ProxyHandler({})).open(req,timeout=10)
    except urllib.error.HTTPError as err:r=err
    obj=json.load(r)
    assert set(obj)=={'code','message','data'} and obj['code']in (code if isinstance(code,tuple) else (code,)) and r.status==(obj['code']//100 or 200),(path,r.status,obj.get('code'),obj.get('message'))
    if isinstance(code,tuple):return obj
    if code:assert obj['data'] is None
    if not code:
        seen.add((req.get_method(),re.sub(r'/[0-9]+(?=/|$)','/{id}',path.split('?')[0])))
        data=obj['data']
        if isinstance(data,dict) and 'records' in data:
            assert set(data)=={'records','total','page','size'}
        return data
def captcha():
    c=call('auth/captcha')
    assert c['expiresIn']==120 and c['image'].startswith('data:image/png;base64,')
    assert base64.b64decode(c['image'].split(',')[1]).startswith(b'\x89PNG\r\n\x1a\n')
    key='captcha:'+c['captchaId']
    assert 115<=int(redis('TTL '+key))<=120
    return dict(captchaId=c['captchaId'],captchaCode=redis('GET '+key))

def creds(email,password):
    return dict(email=email,password=password,**captcha())

def account():
    email=secrets.token_hex(8)+'@example.invalid'
    password=secrets.token_hex(14)
    body=creds(email,password)
    uid=call('auth/register',body)['id']
    call('auth/login',body,code=40002)
    return uid,call('auth/login',creds(email,password))['token']

host='http://127.0.0.1:18080'
def raw(path,token=None,data=None,typ='multipart/form-data; boundary=test'):
    req=u.Request(host+path,data=data,headers={'Content-Type':typ})
    if token:req.add_header('Authorization','Bearer '+token)
    try:return u.build_opener(u.ProxyHandler({})).open(req,timeout=20)
    except urllib.error.HTTPError as e:return e
def upload(b,code=0,typ='multipart/form-data; boundary=test'):
    r=raw('/api/admin/files/images',a,b'--test\r\nContent-Disposition: form-data; name="file"; filename="a.png"\r\nContent-Type: image/png\r\n\r\n'+b+b'\r\n--test--\r\n',typ)
    j=json.load(r)
    if not code:seen.add(('POST','admin/files/images'))
    assert (r.status,j['code'])==(code//100 or 200,code)
    if not code:return j['data']['url']

def identity():
    uid,x=account()
    me='users/me'
    assert call(me,token=x)['id']==uid
    call('auth/logout',token=x,method='POST')
    call(me,token=x,code=40102)
    call(me,token='invalid',code=40102)
    uid,x=account()
    p='admin/users/'+uid
    call(p,dict(status='DISABLED'),a,method='PATCH')
    call(me,token=x,code=40302)
    call(p,dict(status='ENABLED'),a,method='PATCH')
    call(me,token=x,code=40102)
    call('admin/users',token=t,code=40301)
    call('admin/users',token=a)
    profile=dict(nickname='<b>文本</b>',phone=None)
    assert call(me,profile,t,method='PUT')['nickname']==profile['nickname']
    call('auth/login',creds(env['ADMIN_EMAIL'],secrets.token_hex(12)),code=40101)
    print('identity OK')

def catalog():
    c='admin/categories'
    v=dict(name=secrets.token_hex(6),sort=8)
    p=c+'/'+call(c,v,a)['id']
    call(c,v,a,40901)
    assert call(c+'?keyword='+v['name'],token=a)['records']==[call(p,token=a)]
    call(p,dict(v,sort=7),a,method='PUT')
    call(p,token=a,method='DELETE')
    call('categories')
    assert not call('products?keyword=%27%25')['records']
    call('products?size=101',code=40001)
    png=next(Path('tmp/m4/uploads').glob('*.png')).read_bytes()
    upload(b'bad',40001)
    upload(png.ljust(5242881,b'x'),41301)
    upload(b'x',41301,'multipart/form-data')
    url=upload(png.ljust(5242880,b'x'))
    for token in [None,t,a]:
        assert len(raw(url,token).read())==5242880
        assert raw('/uploads/missing.png',token).status==404
    return url

def warm():
    call('home')
    assert redis('EXISTS mall:home')=='1'

def cold():
    assert redis('EXISTS mall:home')=='0'

def direct(s,n=1):
    return dict(source='DIRECT',skuId=s,quantity=n)

def submit(sel,user):
    items=call('orders/preview',sel,user)['items']
    return dict(**sel,requestId=str(uuid.uuid4()),receiver='演示用户',phone='00000000000',address='示例校区',
                expectedItems=[{k:l[k] for k in ('skuId','quantity','unitPrice')} for l in items])

def action(path,user,code=0):
    return call(path,token=user,code=code,method='POST')

def products(url):
    global pid,path,form,s1,s2
    cat=call('categories')[0]['id']
    skus=[dict(color='白',model=m,stock=5,price=q) for m,q in [('A','2.00'),('B','9999999999.99')]]
    form=dict(categoryId=cat,name='M4'+secrets.token_hex(4),description='演示',cover=url,images=[url],
              status='ON_SALE',recommended=False,skus=skus)
    warm()
    item=call('admin/products',form,a)
    cold()
    pid=item['id']
    path='admin/products/'+pid
    s1,s2=[x['id'] for x in item['skus']]
    call('admin/products',token=a)
    call(path,token=a)
    for status in ['OFF_SALE','ON_SALE']:
        warm()
        call('admin/products/status',dict(ids=[pid],status=status),a,method='PATCH')
        cold()
    fav='favorites/'+pid
    call(fav,token=t,method='PUT')
    assert call(fav,token=t)['favorited']
    call('favorites',token=t)
    call(fav,token=t,method='DELETE')
    body=submit(direct(s2),t)
    call('orders/preview',direct(s2,2),t,40001)
    body['quantity']=body['expectedItems'][0]['quantity']=2
    call('orders',body,t,40001)
    assert stock(s2)==5
    print('catalog + amount OK',pid,s1,s2)

def stock(s):
    return next(x['stock'] for x in call('products/'+pid)['skus'] if x['id']==s)

def flow():
    c='cart/items'
    i=call(c,dict(skuId=s1,quantity=1),t)['id']
    call(c+'/'+i,dict(quantity=2),t,method='PATCH')
    call(c,dict(items=[dict(id=i,selected=True)]),t,method='PATCH')
    call(c+'/'+i,token=b,code=40401,method='DELETE')
    assert call(c,token=t)[0]['quantity']==2
    call(c+'/'+i,token=t,method='DELETE')
    call(c+'?confirm=true',token=t,method='DELETE')
    i=call(c,dict(skuId=s1,quantity=1),t)['id']
    body=submit(dict(source='CART',cartItemIds=[i]),t)
    warm()
    order=call('orders',body,t)
    cold()
    assert order['amount']=='2.00' and order['createdAt'].endswith('+08:00') and isinstance(order['id'],str)
    path='orders/'+order['id']
    assert call('orders',body,t)==order and not call(c,token=t)
    call('orders',token=t)
    call(path,token=b,code=40401)
    call(path,token=t)
    call('admin/orders',token=a)
    call('admin/'+path,token=a)
    action(path+'/pay',t)
    action('admin/'+path+'/ship',a)
    assert action(path+'/receive',t)['status']=='COMPLETED'
    for k in ['monthly-sales','category-orders']:
        call('admin/statistics/'+k+'?year=2026',token=a)
    for prefix,user in [('',t),('admin/',a)]:
        cancel=prefix+'orders/'+call('orders',submit(direct(s1),t),t)['id']+'/cancel'
        warm()
        action(cancel,user)
        cold()
        action(cancel,user,40904)
        assert stock(s1)==4
    return order

def race(n,fn):
    barrier=threading.Barrier(n,timeout=20)
    def run(i):
        barrier.wait()
        return fn(i)
    with concurrent.futures.ThreadPoolExecutor(n) as pool:
        return list(pool.map(run,range(n)))

def concurrency(order):
    # 只操作本轮新建的两个规格，先用第二个规格做 20 人争 5 件
    form['name']+='改'
    form['skus'][0].update(id=s1,stock=4)
    form['skus'][1].update(id=s2,price='3.00')
    warm()
    call(path,form,a,method='PUT')
    cold()
    users=[account()[1] for _ in range(20)]
    bodies=[submit(direct(s2),x) for x in users]
    c='cart/items'
    ids=[call(c,dict(skuId=s,quantity=1),t)['id'] for s in [s1,s2]]
    cart=submit(dict(source='CART',cartItemIds=ids),t)
    results=race(20,lambda i:call('orders',bodies[i],users[i],(0,40903)))
    wins=[r['data']['id'] for r in results if not r['code']]
    assert len(set(wins))==len(wins)==5 and stock(s2)==0
    print('20 contenders, 5 winners',wins,'stock=0')
    before=call('orders',token=t)['total']
    call('orders',cart,t,40903)
    assert stock(s1)==4 and len(call(c,token=t))==2 and call('orders',token=t)['total']==before
    body=submit(direct(s1),b)
    orders=race(6,lambda _:call('orders',body,b))
    oid=orders[0]['id']
    assert all(o['id']==oid for o in orders) and stock(s1)==3
    op='orders/'+oid
    result=race(2,lambda i:call(op+['/pay','/cancel'][i],token=b,code=(0,40904),method='POST'))
    assert sorted(x['code'] for x in result)==[0,40904]
    state=call(op,token=b)['status']
    assert (state,stock(s1)) in [('CANCELLED',4),('PENDING_SHIPMENT',3)]
    print('rollback OK, idempotency x6, pay/cancel',oid,state)
    form['skus']=form['skus'][1:]
    form['skus'][0]['stock']=0
    form['categoryId']=next(x['id'] for x in call('categories') if x['id']!=form['categoryId'])
    call(path,form,a,method='PUT')
    assert call('orders/'+order['id'],token=t)['items']==order['items']
    warm()
    call(path,token=a,method='DELETE')
    cold()
    print('snapshot OK, routes',len(seen))
    assert len(seen)==48,sorted(seen)


if __name__=='__main__':
    assert __debug__ and Path('tmp/m4/uploads').is_dir()
    a=call('admin/auth/login',creds(env['ADMIN_EMAIL'],env['ADMIN_PASSWORD']))['token']
    _,t=account()
    _,b=account()
    identity()
    products(catalog())
    order=flow()
    print('flow OK',order['id'])
    concurrency(order)

    sessions=dict(user=t,admin=a,logoutUser=account()[1])
    subprocess.run(['node','tests/backend/m4-newman.cjs'],input=json.dumps(sessions).encode(),check=True)
