package com.campus.mall.assistant;

import com.campus.mall.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import java.util.*;

@Component
class AssistantRateLimiter {
    private static final DefaultRedisScript<Long> COUNT = new DefaultRedisScript<>("""
            local n = redis.call('INCR', KEYS[1])
            if n == 1 then redis.call('EXPIRE', KEYS[1], 60) end
            return n
            """, Long.class);
    private final StringRedisTemplate redis;
    private final int limit;
    private final Map<String,Integer> local = new HashMap<>();
    private long reset;

    AssistantRateLimiter(StringRedisTemplate redis, @Value("${mall.ai.rate-limit-per-minute}") int limit) {
        this.redis = redis;
        this.limit = limit > 0 ? limit : 20;
    }

    // 返回 false 表示仅能使用本地规则，Redis 故障时仍限制请求数。
    boolean check(String ip) {
        Long count;
        try {
            count = redis.execute(COUNT,List.of("mall:assistant:rate:" + ip));
        } catch (DataAccessException e) {
            count = null;
        }
        if ((count == null ? localCount(ip) : count) > limit)
            throw new ApiException(42901,"咨询过于频繁，请稍后再试");
        return count != null;
    }

    private synchronized int localCount(String ip) {
        long now = System.currentTimeMillis();
        if (now >= reset) {
            local.clear();
            reset = now + 60_000;
        }
        return local.merge(ip,1,Integer::sum);
    }
}
