package com.campus.mall.support;

import com.campus.mall.common.ApiException;
import com.campus.mall.order.OrderService;
import com.campus.mall.order.Orders.*;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessResourceFailureException;
import com.campus.mall.security.Sessions;
import com.campus.mall.user.UserMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderSupportTest {
    private final OrderService orders = mock(OrderService.class);
    private final SupportRateLimiter limiter = mock(SupportRateLimiter.class);
    private final OrderSupportService service = new OrderSupportService(orders, limiter,
            new KnowledgeBase(new ClassPathResource("support/knowledge.json")));

    @Test void rejectMissingOwnerBeforeLookup() {
        for (String user : new String[]{null, "", " "})
            assertEquals(401, assertThrows(ApiException.class, () -> service.ask(user, 1, "订单状态")).status());
        verifyNoInteractions(orders, limiter);
    }

    @Test void expiredSessionRejectedBeforeLookup() {
        String key = UUID.randomUUID().toString();
        var users = mock(UserMapper.class);
        var redis = mock(StringRedisTemplate.class);
        var sessions = new Sessions(key, redis, users);
        var encoder = new NimbusJwtEncoder(new ImmutableSecret<>(
                new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        var claims = JwtClaimsSet.builder().subject("1").id("test").claim("role","USER")
                .issuedAt(Instant.now().minusSeconds(7201)).expiresAt(Instant.now().minusSeconds(1)).build();
        var jwt = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims));
        assertEquals(40102, assertThrows(ApiException.class, () -> sessions.verify(jwt.getTokenValue())).result().code());
        verifyNoInteractions(users, redis);
    }

    @Test void neverReuseFactsOnFailure() {
        var h = new Header("1","demo","2",State.PENDING_PAYMENT,"1.00","2026-12-16T10:00:00+08:00",
                "private","private","private",null,null,null,null);
        when(orders.detail("2",1)).thenReturn(new Detail(h, List.of()))
                .thenThrow(new DataAccessResourceFailureException("private"));
        var reply = service.ask("2",1,"什么时候能发货");
        assertNull(reply.order().amount());
        assertTrue(reply.order().events().isEmpty());
        assertFalse(reply.toString().contains("private"));
        var error = assertThrows(ApiException.class, () -> service.ask("2",1,"什么时候能发货"));
        assertEquals(50302, error.result().code());
        assertFalse(error.getMessage().contains("private"));
        verify(orders, times(2)).detail("2",1);
    }
}
