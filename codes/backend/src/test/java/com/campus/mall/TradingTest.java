package com.campus.mall;

import com.campus.mall.cart.CartService;
import com.campus.mall.common.ApiException;
import com.campus.mall.order.*;
import com.campus.mall.order.Orders.*;
import com.campus.mall.statistics.StatisticsController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class TradingTest {
    @Autowired JdbcTemplate db;
    @Autowired CartService cart;
    @Autowired Checkout checkout;
    @Autowired OrderService orders;
    @Autowired OrderActions actions;
    @Autowired StatisticsController statistics;

    @Test
    void cartRetrySnapshotAndCancellation() {
        String user=db.queryForObject("SELECT id FROM sys_user WHERE email='demo@example.invalid' AND role='USER'",String.class);
        long sku=db.queryForObject("""
                SELECT s.id FROM product_sku s JOIN product p ON s.product_id=p.id
                WHERE s.active=1 AND p.deleted=0 AND p.status='ON_SALE' AND s.stock>=2
                ORDER BY s.id LIMIT 1""",Long.class);
        var item=cart.add(user,sku,1);
        var selection=new Selection(Source.CART,null,null,List.of(item.id()));
        var line=checkout.preview(user,selection).items().get(0);
        var request=new Submit(Source.CART,null,null,selection.cartItemIds(),"演示","00000000000","示例校区",
                UUID.randomUUID().toString(),List.of(new Expected(line.skuId(),1,line.unitPrice())));
        var order=orders.submit(user,request);
        assertEquals(order,orders.submit(user,request));
        assertEquals(item.stock()-1,stock(sku));
        assertTrue(cart.list(user).stream().noneMatch(i->i.id().equals(item.id())));
        db.update("UPDATE product_sku SET active=0 WHERE id=?",sku);
        assertEquals(List.of(line),orders.detail(user,Long.parseLong(order.header().id())).items());
        long id=Long.parseLong(order.header().id());
        assertEquals(State.CANCELLED,actions.move(user,id,State.CANCELLED).header().status());
        var error=assertThrows(ApiException.class,()->actions.move(user,id,State.CANCELLED));
        assertEquals(40904,error.result().code());
        assertEquals(item.stock(),stock(sku));
    }

    private int stock(long sku) {
        return db.queryForObject("SELECT stock FROM product_sku WHERE id=?",Integer.class,sku);
    }

    @Test
    void invalidSelectionAndYear() {
        assertThrows(ApiException.class,()->checkout.preview("1",new Selection(Source.CART,null,null,List.of("2","2"))));
        assertThrows(ApiException.class,()->statistics.monthly("12"));
    }

    @Test
    void completeYearAndCategoryDenominator() {
        var months=statistics.monthly("2026").data();
        assertEquals(12,months.size());
        for(int i=0;i<12;i++) assertEquals(i+1,months.get(i).month());
        var shares=statistics.categories("2026").data();
        assertEquals(1,shares.stream().mapToDouble(c->c.ratio().doubleValue()).sum(),0.00005*shares.size()+1e-10);
    }
}
