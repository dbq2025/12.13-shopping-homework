"""Run from repository root against mysql-m4 and 18080 only."""
from m4 import call, redis
from concurrent.futures import ThreadPoolExecutor
from statistics import median
from time import perf_counter
import subprocess
import re
import sys
import json
import threading
import urllib.request as http

client = threading.local()

def sql(statement):
    args = ['docker','compose','-p','campus-mall','-f','compose.yaml',
            '-f','tests/backend/compose.m4.yaml','exec','-T','mysql-m4','sh','-c',
            'MYSQL_PWD=$MYSQL_PASSWORD mysql -N -B -r -ucampus campus_mall']
    return subprocess.check_output(args,input=statement.encode()).decode()

def seed():
    rows = sql("""
    START TRANSACTION;
    INSERT INTO product(category_id,name,description,cover,images,recommended,status,deleted)
    WITH RECURSIVE nums(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM nums WHERE n<1000)
    SELECT 1+MOD(n,4),CONCAT('M4Perf-',n),'sample',p.cover,p.images,0,'ON_SALE',0
      FROM nums JOIN product p ON p.id=1
     WHERE NOT EXISTS (SELECT 1 FROM product WHERE name LIKE 'M4Perf-%');
    INSERT INTO product_sku(product_id,color,model,price,stock,active)
    SELECT id,'blue','basic',19.90,30,1 FROM product p WHERE name LIKE 'M4Perf-%'
      AND NOT EXISTS (SELECT 1 FROM product_sku s WHERE s.product_id=p.id);
    COMMIT;
    SELECT id FROM product WHERE name LIKE 'M4Perf-%' ORDER BY id;
    """).splitlines()
    assert len(rows)==1000
    redis('DEL mall:home')
    return rows

def measure(path):
    if not hasattr(client, 'opener'):
        client.opener = http.build_opener(http.ProxyHandler({}))
    start=perf_counter()
    if '--include-setup' in sys.argv:
        data=call(path)
    else:
        with client.opener.open('http://127.0.0.1:18080/api/'+path,timeout=10) as response:
            obj=json.load(response)
            assert response.status==200 and obj['code']==0
            data=obj['data']
    elapsed=(perf_counter()-start)*1000
    if '?' in path:
        assert data['total']==1000 and len(data['records'])==20
    if path.startswith('products/'):
        assert data['id']==path.split('/')[1]
    return elapsed

def bench(paths):
    with ThreadPoolExecutor(10) as pool:
        list(pool.map(measure,paths[:20]))
        samples=sorted(pool.map(measure,paths))
    print(paths[0],len(samples),'success, median/P95 ms',round(median(samples),3),round(samples[94],3))

def plans():
    # 配对测量同一 SQL，忽略索引只作用于当前查询。
    where=" WHERE category_id=1 AND status='ON_SALE' AND deleted=0 ORDER BY id DESC"
    queries=['SELECT id FROM product IGNORE INDEX(category_id)'+where+' LIMIT 20',
             'SELECT id FROM product'+where+' LIMIT 20',
             'SELECT id FROM product'+where]
    result=sql(''.join('EXPLAIN ANALYZE '+q+';' for q in queries*6))
    times=[float(x) for x in re.findall(r'^-> .*?actual time=[0-9.]+[.][.]([0-9.]+) rows=',result,re.M)]
    assert len(times)==18
    print('SQL ms (ignore/index/all)',[median(times[3+i::3]) for i in range(3)])
    print(result[:1350])

if __name__=='__main__':
    ids=seed()
    bench(['products/'+x for x in ids[::10]])
    bench(['products?keyword=M4Perf-&size=20&page='+str(i%50+1) for i in range(100)])
    if '--http-only' in sys.argv:
        sys.exit(0)
    cold,hit=[],[]
    for i in range(11):
        redis('DEL mall:home')
        cold.append(measure('home'))
        assert redis('EXISTS mall:home')=='1'
        hit.append(measure('home'))
    print('home miss/hit ms',median(cold[1:]),median(hit[1:]))
    plans()
