package com.campus.mall.assistant;

import com.campus.mall.assistant.Assistant.*;
import com.campus.mall.category.CategoryMapper;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={
        "mall.ai.enabled=true","mall.ai.model=mock","mall.ai.api-key=mock-only"})
class AssistantModelTest {
    @LocalServerPort int port;
    @Autowired ObjectMapper json;
    @Autowired AssistantMapper mapper;
    @Autowired CategoryMapper categories;
    static HttpServer server;
    static ExecutorService pool = Executors.newCachedThreadPool();
    AtomicInteger calls = new AtomicInteger();
    volatile JsonNode sent;
    volatile boolean authorized;
    volatile int status = 200;
    volatile byte[] body, reasonBody;
    volatile CountDownLatch entered, release;
    static String base;
    AssistantService service;

    @DynamicPropertySource
    static void upstream(DynamicPropertyRegistry properties) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.setExecutor(pool);
        server.start();
        base = "http://127.0.0.1:"+server.getAddress().getPort()+"/v1";
        properties.add("mall.ai.base-url",() -> base);
    }

    @BeforeEach
    void start() throws Exception {
        server.createContext("/", exchange -> {
            try (exchange) {
                calls.incrementAndGet();
                authorized = "POST".equals(exchange.getRequestMethod()) &&
                        "/v1/chat/completions".equals(exchange.getRequestURI().getPath()) &&
                        "Bearer mock-only".equals(exchange.getRequestHeaders().getFirst("Authorization"));
                sent = json.readTree(exchange.getRequestBody());
                if (status==0) return;
                if (status==307) exchange.getResponseHeaders().set("Location","/other");
                byte[] bytes = reasonBody!=null && sent.at("/messages/0/content").asText().contains("candidates") ? reasonBody : body;
                exchange.sendResponseHeaders(status,bytes.length);
                if (entered!=null) {
                    entered.countDown();
                    try { release.await(12,TimeUnit.SECONDS); }
                    catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                }
                exchange.getResponseBody().write(bytes);
            }
        });
        service = build(true,"mock-only",8000);
        respond(delta("SEARCH").put("category","耳机").toString());
    }

    @AfterEach
    void close() {
        if (release!=null) release.countDown();
        server.removeContext("/");
    }

    @AfterAll
    static void stop() {
        server.stop(0);
        pool.shutdownNow();
    }

    AssistantService build(boolean enabled, String key, int timeout) throws IOException {
        return new AssistantService(mapper,categories,new AssistantModelClient(json,enabled,base,"mock",key,timeout));
    }

    ObjectNode delta(String intent) {
        var obj = json.createObjectNode().put("intent",intent).put("useCurrentProduct",false);
        for (String field : List.of("category","minPrice","maxPrice","color","model","referenceIndex","scenario","sort"))
            obj.putNull(field);
        obj.putArray("clearFields");
        obj.putArray("attributes");
        return obj;
    }

    void respond(String content) throws IOException {
        body = json.writeValueAsBytes(Map.of("choices",List.of(Map.of("finish_reason","stop",
                "message",Map.of("content",content)))));
    }

    Reply ask(Request request, ObjectNode delta) throws Exception {
        respond(delta.toString());
        int before = calls.get();
        var answer = service.chat(request,true);
        assertEquals(before+1,calls.get());
        assertEquals("MODEL",answer.mode());
        return answer;
    }

    Request question() { return new Request("耳机",null,null,null); }

    @Test
    void publicEndpointSwitchesModesOverHttp() throws Exception {
        var client = HttpClient.newHttpClient();
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/assistant/chat"))
                .header("Content-Type","application/json")
                .POST(HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(question()))).build();
        for (int code : List.of(200,429)) {
            status = code;
            var response = client.send(request,HttpResponse.BodyHandlers.ofByteArray());
            assertEquals(200,response.statusCode());
            var result = json.readTree(response.body());
            assertEquals(0,result.get("code").intValue());
            assertEquals(code==200 ? "MODEL" : "LOCAL",result.at("/data/mode").asText());
            assertEquals("耳机",result.at("/data/products/0/categoryName").asText());
            assertTrue(authorized);
        }
        assertEquals(2,calls.get());
    }

    @Test
    void reasonMustReferToCurrentCandidate() throws Exception {
        var req=new Request("推荐耳机",null,null,null);
        for (var result:List.of("{\"ref\":\"P1\",\"fact\":1}","{\"ref\":\"P9\",\"fact\":1}",
                "{\"ref\":\"P1\",\"fact\":500}","{\"ref\":\"P1\",\"fact\":1,\"text\":\"免费\"}")) {
            int before=calls.get();
            respond(result);
            reasonBody=body;
            respond(delta("SEARCH").put("category","耳机").toString());
            var answer=service.chat(req,true);
            assertEquals(before+2,calls.get());
            assertEquals("MODEL",answer.mode());
            assertEquals(before==0?"MODEL":"TEMPLATE",answer.answerMode());
            assertFalse(answer.answer().contains("免费"));
            assertFalse(sent.at("/messages/1/content").asText().contains("推荐耳机"));
            assertFalse(answer.products().isEmpty());
        }
    }

    @Test
    void refinementCannotSilentlyRaiseBudget() throws Exception {
        var before = service.chat(new Request("200元以内的耳机",null,null,null),false);
        respond(delta("REFINE").put("color","黑色").put("maxPrice","500.00").toString());
        var answer = service.chat(new Request("黑色的呢",before.context(),null,null),true);
        assertEquals("LOCAL",answer.mode());
        assertEquals("200.00",answer.context().maxPrice());
    }

    @Test
    void minimalProtocolAndRealSkuChain() throws Exception {
        var start = ask(new Request("想买戴在耳朵上听歌的，预算两张百元钞",null,null,null),
                delta("SEARCH").put("category","耳机").put("maxPrice","200.00"));
        assertTrue(authorized);
        assertEquals("mock",sent.get("model").asText());
        assertEquals("json_object",sent.at("/response_format/type").asText());
        assertEquals(256,sent.get("max_tokens").asInt());
        assertFalse(sent.get("stream").asBoolean());
        assertFalse(sent.get("enable_thinking").asBoolean());
        assertEquals("system",sent.at("/messages/0/role").asText());
        assertTrue(sent.at("/messages/0/content").asText().contains("clearFields"));
        var black = ask(new Request("黑色的呢",start.context(),null,null),delta("REFINE").put("color","黑色"));
        assertEquals("200.00",black.context().maxPrice());
        assertTrue(black.products().size()>=2);
        var second = black.products().get(1);
        assertEquals("黑色",second.color());
        var price = ask(new Request("第二款多少钱",black.context(),null,null),delta("PRICE").put("referenceIndex",2));
        assertEquals(second,price.products().get(0));
        assertEquals(black.context().references(),price.context().references());
        var white = ask(new Request("这款还有白色吗",price.context(),second.id(),second.skuId()),
                delta("STOCK").put("color","白色").put("useCurrentProduct",true));
        assertEquals(second.id(),white.products().get(0).id());
        assertEquals("白色",white.products().get(0).color());
        var input = json.readTree(sent.at("/messages/1/content").asText());
        assertTrue(input.get("hasCurrentProduct").asBoolean());
        assertEquals(black.products().size(),input.get("referenceCount").intValue());
        assertEquals("200.00",input.at("/previousFilters/maxPrice").asText());
        assertFalse(input.toString().matches(".*(productId|skuId|keyword|references|token|第二款).*"));
        var detail = ask(new Request("这款支持主动降噪吗",white.context(),second.id(),second.skuId()),
                delta("DETAIL").put("useCurrentProduct",true).set("attributes",json.createArrayNode().add("ANC")));
        assertTrue(detail.products().isEmpty());
        assertTrue(detail.answer().contains("无法确认"));
        int before=calls.get();
        assertNull(service.chat(new Request("预算不限",black.context(),null,null),true).context().maxPrice());
        assertEquals(before,calls.get());
    }

    @Test
    void invalidOutputCannotOverrideFilters() throws Exception {
        var req = new Request("200元以内黑色耳机",null,null,null);
        var valid = delta("SEARCH").put("category","耳机").put("maxPrice","200.00").put("color","黑色");
        var local = service.chat(req,false);
        for (var bad : List.of("invalid","{}",valid+"{}",valid.toString().replaceFirst("\\{","{\"color\":null,"),
                valid.deepCopy().put("id","5").toString(),valid.deepCopy().put("category","不存在").toString(),
                valid.deepCopy().put("category","键盘").toString(),valid.deepCopy().put("color","白色").toString(),
                valid.deepCopy().put("maxPrice","500.00").toString(),valid.deepCopy().put("maxPrice",200).toString(),
                valid.deepCopy().put("referenceIndex",3).toString(),valid.deepCopy().put("attribute","FAKE").toString(),
                valid.deepCopy().put("intent","FAKE").toString(),valid.deepCopy().put("useCurrentProduct",true).toString())) {
            respond(bad);
            assertEquals(local,service.chat(req,true));
        }
    }

    @Test
    void failuresDoNotRetryOrRedirect() {
        for (int code : List.of(401,429,500,503,307,0,200)) {
            status = code;
            if (code==200) body = new byte[0];
            int before = calls.get();
            assertEquals("LOCAL",service.chat(question(),true).mode());
            assertEquals(before+1,calls.get());
        }
    }

    @Test
    void noPermissionNoRequest() throws Exception {
        for (String url : List.of("http://example.com","http://127.0.0.2","http://localhost.example",
                "https://user@example.com","https://example.com?q=1","https://example.com/#x","file:/tmp"))
            assertNull(AssistantModelClient.endpoint(url,"mock-only"));
        assertNull(AssistantModelClient.endpoint(base,"not-a-placeholder"));
        assertNotNull(AssistantModelClient.endpoint("http://localhost:1234","mock-only"));
        assertNotNull(AssistantModelClient.endpoint("https://api.siliconflow.cn/v1","mock-only"));
        assertEquals("LOCAL",build(false,"mock-only",8000).chat(question(),true).mode());
        assertEquals("LOCAL",build(true,"",8000).chat(question(),true).mode());
        var redis = mock(StringRedisTemplate.class, invocation -> {throw new DataAccessResourceFailureException("down");});
        var controller = new AssistantController(service,new AssistantRateLimiter(redis,1));
        var request = new org.springframework.mock.web.MockHttpServletRequest();
        assertEquals("LOCAL",controller.chat(question(),request).data().mode());
        assertEquals(0,calls.get());
    }

    @Test
    void twoSlowBodiesBoundedByEightSeconds() throws Exception {
        entered = new CountDownLatch(2);
        release = new CountDownLatch(1);
        long start = System.nanoTime();
        var first = pool.submit(() -> service.chat(question(),true));
        var second = pool.submit(() -> service.chat(question(),true));
        assertTrue(entered.await(5,TimeUnit.SECONDS));
        assertEquals("LOCAL",service.chat(question(),true).mode());
        assertEquals("LOCAL",first.get(10,TimeUnit.SECONDS).mode());
        assertEquals("LOCAL",second.get(2,TimeUnit.SECONDS).mode());
        long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime()-start);
        assertTrue(elapsed>=7500 && elapsed<11000);
        assertEquals(2,calls.get());
        release.countDown();
        assertEquals("MODEL",service.chat(question(),true).mode());
    }
}
