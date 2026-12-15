package com.campus.mall.assistant;

import com.campus.mall.assistant.Assistant.*;
import com.campus.mall.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
public record AssistantController(AssistantService service, AssistantRateLimiter limiter) {
    @PostMapping("/api/assistant/chat")
    public Result<Reply> chat(@Valid @RequestBody Request body, HttpServletRequest request) {
        boolean allowModel = limiter.check(request.getRemoteAddr());
        return Result.ok(service.chat(body,allowModel));
    }
}
