package com.campus.mall.auth;

import com.campus.mall.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
public class CaptchaController {
    private final CaptchaService service;

    public CaptchaController(CaptchaService service) {
        this.service = service;
    }

    @GetMapping("/api/auth/captcha")
    public Result<CaptchaService.Captcha> captcha() throws IOException {
        return Result.ok(service.create());
    }
}
