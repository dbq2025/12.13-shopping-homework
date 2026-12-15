"""先将隔离库同一时点的有效 SKU 以制表符分隔输出至 stdin，列见 E2.md。"""
from decimal import Decimal
import sys
from eval import ask, cases

rows={}
for line in sys.stdin:
    sku,pid,name,color,model,price,stock=line.rstrip().split('\t')
    rows[sku]=(pid,name,color,model,price,int(stock))

count=0
context=None


def run(q, check, follow=False):
    global context,count
    d=ask(int(sys.argv[1]), q, context if follow else None)
    context=d['context']
    assert d['mode']=='LOCAL' and check(d,d['products'],context),q
    for p in d['products']:
        assert rows[p['skuId']]==tuple(p[k] for k in ['id','name','color','model','price','stock']),q
        if d['intent'] in ['SEARCH','REFINE']:
            for spec in ['color','model']:
                assert not context[spec] or context[spec]==p[spec],q
            assert Decimal(context['minPrice'] or '0')<=Decimal(p['price'])<=Decimal(context['maxPrice'] or 'Infinity')
        count+=1


cases(run)
print('SQL verified cards:',count)
