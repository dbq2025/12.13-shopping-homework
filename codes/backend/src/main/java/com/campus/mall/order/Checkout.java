package com.campus.mall.order;

import com.campus.mall.cart.CartMapper;
import com.campus.mall.common.*;
import com.campus.mall.order.Orders.*;
import com.campus.mall.product.Catalog;
import com.campus.mall.product.ProductMapper;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class Checkout {
    private static final BigDecimal MAX_AMOUNT=new BigDecimal("9999999999.99");

    private static void checkAmount(BigDecimal amount) {
        if(amount.compareTo(MAX_AMOUNT)>0) throw new ApiException(40001,"订单金额超出范围");
    }
    private final CartMapper cart;
    private final ProductMapper products;
    private final OrderMapper orders;
    private final OrderItemMapper items;
    private final HomeCache cache;

    Checkout(CartMapper cart,ProductMapper products,OrderMapper orders,OrderItemMapper items,HomeCache cache) {
        this.cart=cart;
        this.products=products;
        this.orders=orders;
        this.items=items;
        this.cache=cache;
    }

    private static ApiException changed() { return new ApiException(40905,"结算内容变化，请重新预览"); }
    private static ApiException unavailable() { return new ApiException(40902,"商品或规格不可售"); }
    private static ApiException shortage() { return new ApiException(40903,"库存不足"); }

    private SortedMap<Long,Integer> selection(String user,Selection s,boolean lock) {
        SortedMap<Long,Integer> result=new TreeMap<>();
        if(s.source()==Source.DIRECT) {
            if(s.cartItemIds()!=null || s.skuId()==null || s.quantity()==null || s.quantity()<1)
                throw ApiException.invalid();
            result.put(Catalog.id(s.skuId()),s.quantity());
        } else {
            if(s.skuId()!=null || s.quantity()!=null || s.cartItemIds()==null || s.cartItemIds().isEmpty())
                throw ApiException.invalid();
            Set<Long> ids=new TreeSet<>();
            for(String value:s.cartItemIds())
                if(value==null || !ids.add(Catalog.id(value))) throw ApiException.invalid();
            for(long id:ids) {
                var row=cart.entry(user,id,lock);
                if(row==null && lock) throw changed();
                Paging.required(row);
                if(!row.selected()) throw changed();
                result.put(row.skuId(),row.quantity());
            }
        }
        return result;
    }

    @Transactional(readOnly=true)
    public Quote preview(String user,Selection selection) {
        return quote(selection(user,selection,false),null,null);
    }

    // 先锁全部商品，再按 SKU 升序条件更新。READ_COMMITTED 保证等锁后读到最新目录。
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public long create(String user,Submit body) {
        Map<String,Expected> expected=new HashMap<>();
        BigDecimal sum=BigDecimal.ZERO;
        for(Expected e:body.expectedItems()) {
            BigDecimal price=new BigDecimal(e.unitPrice());
            if(price.signum()<=0 || expected.put(e.skuId(),e)!=null) throw ApiException.invalid();
            sum=sum.add(price.multiply(BigDecimal.valueOf(e.quantity())));
        }
        // 先占用唯一键，再读购物车。预期合计只有与服务器逐行重算结果一致才会提交。
        checkAmount(sum);
        orders.insert(user,body,UUID.randomUUID().toString().replace("-",""),sum.toPlainString());
        long id=orders.lastId();
        var quantities=selection(user,body.selection(),true);
        if(expected.size()!=quantities.size()) throw changed();
        Set<Long> productIds=new TreeSet<>();
        for(long sku:quantities.keySet()) {
            Long product=cart.product(sku);
            if(product==null) throw unavailable();
            productIds.add(product);
        }
        for(long product:productIds) if(products.lock(product)==null) throw unavailable();
        Quote actual=quote(quantities,id,expected);
        if(sum.compareTo(new BigDecimal(actual.amount()))!=0) throw changed();
        if(body.source()==Source.CART)
            for(String value:body.cartItemIds()) cart.remove(user,Catalog.id(value));
        cache.invalidate();
        return id;
    }

    private Quote quote(SortedMap<Long,Integer> quantities,Long order,Map<String,Expected> expected) {
        List<Line> lines=new ArrayList<>();
        BigDecimal total=BigDecimal.ZERO;
        for(var row:quantities.entrySet()) {
            long sku=row.getKey();
            int n=row.getValue();
            var offer=items.offer(sku);
            if(offer==null) throw unavailable();
            BigDecimal subtotal=new BigDecimal(offer.price()).multiply(BigDecimal.valueOf(n));
            Line line=new Line(Long.toString(sku),offer.name(),offer.categoryId(),offer.categoryName(),
                    offer.color(),offer.model(),offer.price(),n,subtotal.toPlainString());
            if(order!=null) {
                if(!line.expected().equals(expected.get(line.skuId()))) throw changed();
                if(items.deduct(sku,n)!=1) throw shortage();
                items.insert(order,line);
            } else if(n>offer.stock()) throw shortage();
            total=total.add(subtotal);
            lines.add(line);
        }
        checkAmount(total);
        return new Quote(lines,total.toPlainString());
    }
}
