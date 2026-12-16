package com.campus.mall.support;

import com.campus.mall.common.ApiException;
import com.campus.mall.support.Support.*;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class SupportTest {
    private final ClassPathResource resource = new ClassPathResource("support/knowledge.json");
    private final KnowledgeBase base = new KnowledgeBase(resource);
    private final SupportService service = new SupportService(base);

    @Test void developmentExamples() {
        assertEquals(24, base.entries().size());
        assertEquals("PRODUCT_SKU", service.ask(new Request(" ＳＫＵ？ ", null)).topicId());
        assertEquals("ORDER_CANCEL", service.ask(new Request("付款后还能取消么", null)).topicId());
        assertEquals("ORDER_CANCEL", service.ask(new Request("那怎么操作", "ORDER_CANCEL")).topicId());
        assertEquals("ACCOUNT_CAPTCHA", service.ask(new Request("验证码呢", "ORDER_CANCEL")).topicId());
        assertEquals("PRODUCT_FAVORITE", service.ask(new Request("怎样取消收藏", null)).topicId());
        assertEquals(Intent.CLARIFY, service.ask(new Request("注册还是登出", null)).intent());
        assertEquals(Intent.UNSUPPORTED, service.ask(new Request("天气如何", "ORDER_SHIP")).intent());
        assertNull(service.ask(new Request("选购电脑", "CART_SELECT")).topicId());
        assertTrue(service.ask(new Request("帮我取消", null)).answer().contains("不能代办"));
        for (var entry : base.entries().values()) {
            for (String suggestion : entry.suggestions()) {
                var reply = service.ask(new Request(suggestion, entry.id()));
                assertTrue(entry.relatedIds().contains(reply.topicId()), entry.id());
            }
        }
    }

    @Test void damagedKnowledgeFailsClosed() throws Exception {
        var json = resource.getContentAsString(StandardCharsets.UTF_8);
        for (String broken : new String[]{"[", "[]", json.replaceFirst("ACCOUNT_REGISTER","ACCOUNT_SESSION"),
                json.replaceFirst("ACCOUNT_CAPTCHA","UNKNOWN"), json.replaceFirst("LOGIN","ORDER_DETAIL"),
                json.replaceFirst("AuthService.register POST /api/auth/register",""),
                json.replaceFirst("\"answer\": \"[^\"]+\"", "\"answer\": \"\"")}) {
            var bad = new KnowledgeBase(new ByteArrayResource(broken.getBytes(StandardCharsets.UTF_8)));
            assertEquals(50302, assertThrows(ApiException.class, bad::entries).result().code());
        }
    }
}
