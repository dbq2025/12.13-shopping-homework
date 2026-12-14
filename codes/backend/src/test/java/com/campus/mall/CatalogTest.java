package com.campus.mall;

import com.campus.mall.product.Catalog.*;
import com.campus.mall.product.ProductService;
import com.campus.mall.category.CategoryMapper;
import com.campus.mall.common.ApiAdvice;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartException;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class CatalogTest {
    @Autowired ProductService products;
    @Autowired CategoryMapper categories;

    @Test
    void priceAndSkuIdentity() {
        String name = UUID.randomUUID().toString();
        String category = categories.all().get(0).id();
        String cover = "/uploads/%032x.png".formatted(1);
        var cheap = new Sku(null,"黑","A","1.00",0);
        var other = new Sku(null,"白","B","2.00",1);
        var input = new Input(category,name,"",cover,List.of(cover),true,Status.ON_SALE,List.of(cheap,other));
        Detail created = products.save(null,input);
        long id = Long.parseLong(created.card().id());
        var filter = new Filter(1,1,name,category,"1.00","1.00",null);
        assertEquals(1,products.list(filter,false).total());
        products.save(id,new Input(category,name,"",cover,List.of(),false,Status.ON_SALE,List.of(other)));
        assertEquals(0,products.list(filter,false).total());
        assertEquals(created,products.save(id,input));
        var batch = new Batch(List.of(created.card().id()),Status.OFF_SALE);
        assertEquals(1,products.change(batch));
        assertEquals(0,products.change(batch));
        assertEquals(0,products.list(filter,false).total());
        assertEquals(1,products.list(filter,true).total());
    }

    @Test
    void malformedMultipart() {
        var response = new ApiAdvice().handle(new MultipartException("bad boundary"));
        assertEquals(413,response.getStatusCode().value());
        assertEquals(41301,response.getBody().code());
    }
}
