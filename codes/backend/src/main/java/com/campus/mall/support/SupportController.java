package com.campus.mall.support;

import com.campus.mall.common.ApiException;
import com.campus.mall.common.Result;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import com.campus.mall.security.Sessions.Principal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

@RestController
public record SupportController(SupportService service, SupportRateLimiter limiter, OrderSupportService orders) {
    // 局部严格解析，避免影响既有接口的 Jackson 转换策略。
    private static final ObjectReader JSON = new ObjectMapper()
            .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).reader();

    @PostMapping(value = Support.FAQ_PATH, consumes = "application/json")
    public Result<Support.Reply> faq(@RequestBody byte[] body, HttpServletRequest request) {
        var question = parse(body, true);
        limiter.check(request.getRemoteAddr());
        return Result.ok(service.ask(question));
    }

    @PostMapping(value = "/api/support/orders/{id}/ask", consumes = "application/json")
    public Result<Support.OrderReply> order(@AuthenticationPrincipal Principal principal, @PathVariable String id,
                                            @RequestBody byte[] body, HttpServletRequest request) {
        if (request.getQueryString() != null || !id.matches("[1-9][0-9]{0,18}")) throw ApiException.invalid();
        long key;
        try {
            key = Long.parseLong(id);
        } catch (NumberFormatException e) {
            throw ApiException.invalid();
        }
        return Result.ok(orders.ask(principal.user().id(), key, parse(body, false).message()));
    }

    private Support.Request parse(byte[] body, boolean faq) {
        JsonNode data;
        try {
            data = JSON.readTree(body);
        } catch (IOException e) {
            throw ApiException.invalid();
        }
        if (!data.path("message").isTextual() || data.size() != (faq && data.has("topicId") ? 2 : 1)
                || data.has("topicId") && !data.get("topicId").isTextual()) throw ApiException.invalid();
        String message = data.get("message").asText().replace('\u00a0', ' ').strip();
        if (message.isEmpty() || message.codePointCount(0, message.length()) > 300) throw ApiException.invalid();
        return new Support.Request(message, data.path("topicId").asText(null));
    }
}
