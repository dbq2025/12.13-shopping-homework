package com.campus.mall.common;

import com.campus.mall.common.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.support.*;
import java.time.Duration;

@org.springframework.stereotype.Component
public record HomeCache(StringRedisTemplate redis) {
    private static final String KEY="mall:home";
    public void invalidate() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            redis.delete(KEY);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            public void afterCommit() { redis.delete(KEY); }
        });
    }

    public String read() { return redis.opsForValue().get(KEY); }
    public void save(String json) { redis.opsForValue().set(KEY,json,Duration.ofSeconds(60)); }
}
