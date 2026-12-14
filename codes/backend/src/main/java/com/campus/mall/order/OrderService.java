package com.campus.mall.order;

import com.campus.mall.common.*;
import com.campus.mall.order.Orders.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

@Service
public record OrderService(OrderMapper orders,OrderItemMapper items,Checkout checkout) {
    // 事务代理返回异常时，失败的写入已回滚。重新查询不受原事务快照影响。
    public Detail submit(String user,Submit body) {
        Long id=orders.existing(user,body.requestId());
        if(id==null) {
            try {
                id=checkout.create(user,body);
            } catch(DuplicateKeyException conflict) {
                id=orders.existing(user,body.requestId());
                if(id==null) throw conflict;
            }
        }
        return detail(user,id);
    }

    public Detail detail(String user,long id) {
        return new Detail(Paging.required(orders.header(id,user)),items.lines(id));
    }

    public Paging<Summary> page(String user,int page,int size,State status,String number) {
        return Paging.of(orders.page(Paging.request(page,size),user,status,number));
    }
}
