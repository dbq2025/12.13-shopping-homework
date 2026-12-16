package com.campus.mall.support;

import com.campus.mall.common.ApiException;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
class SupportRateLimiter {
    private static final DefaultRedisScript<Long> COUNT = new DefaultRedisScript<>("""
            local n = redis.call('INCR', KEYS[1])
            if n == 1 then redis.call('EXPIRE', KEYS[1], 60) end
            return n
            """, Long.class);
    private final StringRedisTemplate redis;
    private final Map<String,Integer> local = new HashMap<>();
    private long reset;

    SupportRateLimiter(StringRedisTemplate redis) {
        this.redis = redis;
    }

    void check(String ip) {
        check("mall:support:faq:" + ip, true);
    }

    void checkOrder(String user) {
        check("mall:support:order:" + user, false);
    }

    private void check(String key, boolean allowFallback) {
        Long count;
        try {
            count = redis.execute(COUNT, List.of(key));
        } catch (DataAccessException e) {
            count = null;
        }
        if (count == null && !allowFallback) throw new ApiException(50302, "订单咨询暂时不可用");
        if ((count == null ? localCount(key) : count) > 20)
            throw new ApiException(42902, "咨询过于频繁，请稍后再试");
    }

    private synchronized int localCount(String ip) {
        long now = System.currentTimeMillis();
        if (now >= reset) {
            local.clear();
            reset = now + 60_000;
        }
        return local.merge(ip, 1, Integer::sum);
    }
}
