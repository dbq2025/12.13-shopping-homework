package com.campus.mall.assistant;

import com.campus.mall.assistant.Assistant.*;
import com.campus.mall.category.CategoryMapper;
import com.campus.mall.common.ApiException;
import com.campus.mall.product.Catalog.*;
import com.campus.mall.product.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest(properties="mall.ai.enabled=false")
@AutoConfigureMockMvc(print=MockMvcPrint.NONE)
@Transactional
class AssistantTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired CategoryMapper categories;
    @Autowired ProductService products;
    @Autowired AssistantService service;
    @Autowired StringRedisTemplate redis;
    private final String client = UUID.randomUUID().toString();

    private Reply send(Object request, int status) throws Exception {
        var result = mvc.perform(post("/api/assistant/chat").servletPath("/api/assistant/chat")
                .header("Authorization","Bearer invalid")
                .with(r -> { r.setRemoteAddr(client); return r; })
                .contentType("application/json").content(json.writeValueAsBytes(request)))
                .andReturn().getResponse();
        assertEquals(status,result.getStatus());
        var body = json.readTree(result.getContentAsByteArray());
        assertEquals(status==200 ? 0 : 40001,body.get("code").asInt());
        if (status!=200) return null;
        assertEquals("LOCAL",body.at("/data/mode").asText());
        return json.treeToValue(body.get("data"),Reply.class);
    }

    private Reply ask(String message, Context context) throws Exception {
        return send(new Request(message,context,null,null),200);
    }

    @Test
    void publicPostAndValidation() throws Exception {
        assertEquals(Intent.CLARIFY,ask("你好",null).intent());
        assertEquals(Intent.UNSUPPORTED,ask("帮我下单",null).intent());
        for (var msg : List.of("  ","x".repeat(301))) send(Map.of("message",msg),400);
        send(Map.of("message","耳机","currentSkuId","1"),400);
        send(Map.of("message","耳机","currentProductId","9999999999999999999"),400);
        send(Map.of("message","耳机","token","test"),400);
        send(Map.of("message","耳机","context",Map.of("references",List.of(Map.of()))),400);
    }

    private Sku sku(String color, String model, String price, int stock) {
        return new Sku(null,color,model,price,stock);
    }

    private Detail create(String name, String description, Sku... rows) {
        return products.save(null,new Input(categories.named("耳机").id(),name,description,
                "/uploads/%032x.png".formatted(1),List.of(),false,Status.ON_SALE,List.of(rows)));
    }

    @Test
    void followUpAndDetail() throws Exception {
        String key = client;
        var white = sku("白色","标准版","158.00",30);
        var black = sku("黑色","Pro","198.00",30);
        var first = create(key+" A","不支持主动降噪",sku("黑色","Pro","150.00",1));
        var second = create(key+" B","校园系列 · 耳机",white,black);
        Reply start = ask("200元以内的耳机《"+key+"》",null);
        Reply color = ask("黑色的呢？",start.context());
        assertEquals(2,color.products().size());
        assertEquals("200.00",color.context().maxPrice());
        assertEquals(Intent.REFINE,color.intent());
        assertEquals(first.card().id(),color.products().get(0).id());
        Reply price = ask("第二款多少钱？",color.context());
        assertEquals("198.00",price.products().get(0).price());
        assertEquals(second.card().id(),price.context().focus().productId());
        assertEquals(color.context().references(),price.context().references());
        var focus = price.context().focus();
        Reply stock = send(new Request("这款还有白色吗？",price.context(),focus.productId(),focus.skuId()),200);
        assertEquals("158.00",stock.products().get(0).price());
        assertEquals("黑色",stock.context().color());
        assertEquals("白色",stock.products().get(0).color());
        assertEquals(Intent.STOCK,stock.intent());
        assertEquals(color.context().references(),stock.context().references());
        Reply detail = ask("这款支持主动降噪吗？",stock.context());
        assertTrue(detail.answer().contains("无法确认"));
        assertTrue(detail.products().isEmpty());
        assertTrue(ask("第一款支持主动降噪吗",stock.context()).answer().contains("不支持主动降噪"));
        assertEquals(Intent.CLARIFY,ask("第三款多少钱",stock.context()).intent());
        assertEquals(Intent.CLARIFY,send(new Request("这款多少钱",null,first.card().id(),focus.skuId()),200).intent());
        assertEquals(1,ask("改成180元以内",color.context()).products().size());
        assertNull(ask("颜色不限",color.context()).context().color());
        assertNull(ask("预算不限",color.context()).context().maxPrice());
        Context next = ask("换成键盘",stock.context()).context();
        assertNull(next.color());
        assertNull(next.focus());
        assertNull(next.maxPrice());
        assertNull(next.keyword());
        assertEquals(categories.named("键盘").id(),next.categoryId());
    }

    @Test
    void skuVisibilityAndLiteralMatching() throws Exception {
        var white = sku("白色","标准版","100.00",1);
        var black = sku("黑色","Pro","190.00",0);
        String key = client+"%_";
        var item = create(key,"",white,black);
        create(client+"QQ","",white);
        assertEquals(1,ask("《"+key+"》",null).products().size());
        assertEquals(item.card().id(),ask("看看"+key,null).products().get(0).id());
        assertTrue(ask("《"+key+"》黑色有货吗",null).answer().contains("缺货"));
        assertTrue(ask("黑色《"+key+"》",null).products().isEmpty());
        var id = item.card().id();
        var stock = send(new Request("这款还有黑色吗",null,id,null),200);
        assertTrue(stock.answer().contains("缺货"));
        assertTrue(stock.products().isEmpty());
        products.save(Long.valueOf(id),new Input(item.card().categoryId(),key,"",item.card().cover(),
                List.of(),false,Status.ON_SALE,List.of(white)));
        assertEquals(Intent.CLARIFY,ask("这款多少钱",stock.context()).intent());
        products.change(new Batch(List.of(id),Status.OFF_SALE));
        assertTrue(ask("《"+key+"》",null).products().isEmpty());
        products.delete(Long.parseLong(id));
        assertTrue(ask("《"+key+"》",null).products().isEmpty());
        assertTrue(ask("S1",null).products().stream().noneMatch(p -> p.name().contains("S10")));
    }

    @Test
    void intentBoundaries() throws Exception {
        var row = sku("黑色","Pro","50.00",2);
        create(client+" A","不支持主动降噪",row);
        var b = create(client+" B","支持主动降噪",row);
        create(client+" C","可能支持主动降噪",row);
        var list = ask("200元以内有货的耳机《"+client+"》",null);
        assertEquals(Intent.SEARCH,list.intent());
        var current = list.products().get(0);
        assertEquals(current.id(),send(new Request("这款耳机多少钱",list.context(),current.id(),current.skuId()),200)
                .products().get(0).id());
        assertEquals(b.card().id(),send(new Request("第二款耳机多少钱",list.context(),current.id(),current.skuId()),200)
                .products().get(0).id());
        assertEquals(Intent.CLARIFY,ask("第二款键盘多少钱",list.context()).intent());
        assertEquals(Intent.SEARCH,ask("第一次购买耳机",null).intent());
        assertEquals(Intent.SEARCH,ask("200元以内有货的耳机",null).intent());
        assertEquals(Intent.SEARCH,ask("两百块以内的耳机",null).intent());
        assertEquals(Intent.SEARCH,ask("两百元的耳机",null).intent());
        assertEquals(Intent.CLARIFY,ask("耳机预算两张百元钞",null).intent());
        assertEquals(Intent.CLARIFY,ask("有货吗",null).intent());
        assertEquals(Intent.STOCK,ask("第二款有货吗",list.context()).intent());
        var matched = ask("有没有支持主动降噪的耳机《"+client+"》",null);
        assertEquals(Intent.SEARCH,matched.intent());
        assertEquals(List.of(b.card().id()),matched.products().stream().map(Product::id).toList());
        assertEquals(Intent.SEARCH,ask("降噪耳机",list.context()).intent());
        assertEquals(Intent.DETAIL,ask("《"+client+" B》耳机支持主动降噪吗",null).intent());
        assertTrue(ask("蓝牙耳机《"+client+"》",null).answer().contains("无法确认"));
    }

    @Test
    void seedFollowUp() throws Exception {
        var search = ask("200 元以内的耳机",null);
        var refined = ask("黑色的呢",search.context());
        assertTrue(refined.products().stream().allMatch(p -> p.color().equals("黑色")
                && p.categoryName().equals("耳机") && Double.parseDouble(p.price())<=200 && p.stock()>0));
        assertEquals(Intent.CLARIFY,ask("第二款和第三款多少钱",refined.context()).intent());
        assertEquals(Intent.CLARIFY,ask("300到100元",refined.context()).intent());
        Context range = ask("100到180元",refined.context()).context();
        assertEquals("100.00",range.minPrice());
        assertEquals("180.00",range.maxPrice());
        assertNull(ask("改成150元以内",range).context().minPrice());
    }

    @Test
    void preserveConstraintsAndCompare() throws Exception {
        var partial=ask("两百以内",null);
        assertEquals(Intent.CLARIFY,partial.intent());
        var first=ask("耳机",partial.context());
        assertEquals("200.00",first.context().maxPrice());
        var range=ask("三百到五百的显示器",null).context();
        assertEquals("300.00",range.minPrice());
        assertEquals("500.00",range.maxPrice());
        var filtered=ask("主动降噪蓝牙耳机",null);
        var refined=ask("黑色的呢",filtered.context());
        assertEquals(List.of(Attribute.ANC,Attribute.BLUETOOTH),refined.context().attributes());
        assertEquals(List.of(Attribute.BLUETOOTH),ask("不要求主动降噪",refined.context()).context().attributes());
        var a=create(client+" A","支持主动降噪。连接方式：无线。",sku("黑色","Pro","100.00",2));
        create(client+" B","支持主动降噪。可能不支持主动降噪。",sku("黑色","Pro","130.00",2));
        var rows=ask("《"+client+"》降噪耳机",null).products();
        assertEquals(List.of(a.card().id()),rows.stream().map(Product::id).toList());
        var pair=ask("最贵的耳机《"+client+"》",null);
        assertEquals("130.00",pair.products().get(0).price());
        var cheaper=ask("便宜一点",pair.context());
        assertEquals("100.00",cheaper.products().get(0).price());
        var comparison=ask("第一款和第二款对比",pair.context());
        assertEquals("30.00",comparison.comparison().difference());
        assertEquals(pair.context(),comparison.context());
        assertEquals(Intent.CLARIFY,ask("第一款和第一款对比",pair.context()).intent());
    }

    @Test
    void limitsAndDatabaseErrors() {
        var limiter = new AssistantRateLimiter(redis,1);
        assertTrue(limiter.check(client));
        assertEquals(42901,assertThrows(ApiException.class,() -> limiter.check(client)).result().code());
        var unavailable = new DataAccessResourceFailureException("offline");
        var down = mock(StringRedisTemplate.class, invocation -> {throw unavailable;});
        var fallback = new AssistantRateLimiter(down,1);
        assertFalse(fallback.check(client));
        assertEquals(42901,assertThrows(ApiException.class,() -> fallback.check(client)).result().code());
        var db = mock(CategoryMapper.class);
        when(db.all()).thenThrow(unavailable);
        assertEquals(50301,assertThrows(ApiException.class,() ->
                new AssistantService(null,db,null).chat(new Request("耳机",null,null,null),false)).result().code());
    }
}
