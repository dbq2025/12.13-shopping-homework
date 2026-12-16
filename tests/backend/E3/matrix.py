"""仓库根目录 python -B tests/backend/E3/matrix.py，限定 E3 本机离线实例。"""
import json
import subprocess
import orders

sku = orders.sql("SELECT s.id FROM product_sku s JOIN product p ON p.id=s.product_id WHERE s.active AND s.stock>10 AND p.status='ON_SALE' AND NOT p.deleted ORDER BY s.stock DESC LIMIT 1")
assert sku.isdigit()
for browser in ['chrome', 'msedge', 'firefox']:
    token = orders.account()[1]
    oid = orders.call('orders', orders.submit(orders.direct(sku), token), token)['id']
    try:
        subprocess.run(['node', 'tests/frontend/e33.cjs', browser],
                       input=json.dumps([token, oid]).encode(), check=True)
    finally:
        orders.call('orders/'+oid+'/cancel', token=token, method='POST')
