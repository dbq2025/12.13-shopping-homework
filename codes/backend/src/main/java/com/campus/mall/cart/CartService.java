package com.campus.mall.cart;

import com.campus.mall.common.*;
import com.campus.mall.product.Catalog;
import com.campus.mall.cart.CartMapper.Item;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CartService {
    public record Change(String id,Integer quantity,Boolean selected) {}
    private final CartMapper cart;

    CartService(CartMapper cart) { this.cart=cart; }

    public List<Item> list(String user) { return cart.list(user,null); }

    private void check(long sku,int quantity) {
        Integer stock=cart.stock(sku);
        if(stock==null) throw new ApiException(40902,"规格不可售");
        if(stock<quantity) throw new ApiException(40903,"库存不足");
    }

    @Transactional
    public Item add(String user,long sku,int quantity) {
        check(sku,quantity);
        cart.add(user,sku,quantity);
        Item item=list(user).stream().filter(i->i.skuId().equals(Long.toString(sku))).findFirst().orElseThrow();
        check(sku,item.quantity());
        return item;
    }

    @Transactional
    public List<Item> change(String user,List<Change> changes) {
        Map<Long,Change> sorted=new TreeMap<>();
        for(Change c:changes) {
            if(c==null || c.id()==null || c.selected()==null && c.quantity()==null
                    || c.quantity()!=null && c.quantity()<1 || sorted.put(Catalog.id(c.id()),c)!=null)
                throw ApiException.invalid();
        }
        sorted.forEach((id,c)->{
            var entry=Paging.required(cart.entry(user,id,true));
            if(c.quantity()!=null || Boolean.TRUE.equals(c.selected()))
                check(entry.skuId(),c.quantity()==null?entry.quantity():c.quantity());
            cart.change(user,id,c.quantity(),c.selected());
        });
        return list(user);
    }

    public void remove(String user,Long id) {
        if(cart.remove(user,id)==0 && id!=null) throw new ApiException(40401,"购物车项不存在");
    }
}
