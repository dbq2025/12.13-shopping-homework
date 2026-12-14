package com.campus.mall.order;

import com.campus.mall.common.*;
import com.campus.mall.order.Orders.*;
import static com.campus.mall.order.Orders.State.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderActions {
    private final OrderMapper orders;
    private final OrderItemMapper items;
    private final HomeCache cache;

    OrderActions(OrderMapper orders,OrderItemMapper items,HomeCache cache) {
        this.orders=orders;
        this.items=items;
        this.cache=cache;
    }

    @Transactional
    public Detail move(String user,long id,State target) {
        State from=switch(target) {
            case PENDING_SHIPMENT,CANCELLED -> PENDING_PAYMENT;
            case SHIPPED -> PENDING_SHIPMENT;
            case COMPLETED -> SHIPPED;
            default -> throw ApiException.invalid();
        };
        if(orders.transition(id,user,from,target)!=1) {
            Paging.required(orders.header(id,user));
            throw new ApiException(40904,"订单状态不允许此操作");
        }
        var lines=items.lines(id);
        if(target==CANCELLED) {
            // 按原 SKU 升序回补，包括已停用规格，不改变其启用状态。
            lines.forEach(items::restore);
            cache.invalidate();
        }
        return new Detail(orders.header(id,user),lines);
    }
}
