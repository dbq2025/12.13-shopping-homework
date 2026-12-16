package com.campus.mall.support;

import com.campus.mall.common.ApiException;
import com.campus.mall.common.Result;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
public record SupportController(SupportService service, SupportRateLimiter limiter) {
    // 局部严格解析，避免影响既有接口的 Jackson 转换策略。
    private static final ObjectReader JSON = new ObjectMapper()
            .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).reader();

    @PostMapping(value = Support.FAQ_PATH, consumes = "application/json")
    public Result<Support.Reply> faq(@RequestBody byte[] body, HttpServletRequest request) {
        JsonNode data;
        try {
            data = JSON.readTree(body);
        } catch (IOException e) {
            throw ApiException.invalid();
        }
        if (!data.path("message").isTextual() || data.size() != (data.has("topicId") ? 2 : 1)
                || data.has("topicId") && !data.get("topicId").isTextual()) throw ApiException.invalid();
        String message = data.get("message").asText().replace('\u00a0', ' ').strip();
        if (message.isEmpty() || message.codePointCount(0, message.length()) > 300) throw ApiException.invalid();
        limiter.check(request.getRemoteAddr());
        return Result.ok(service.ask(new Support.Request(message, data.path("topicId").asText(null))));
    }
}
