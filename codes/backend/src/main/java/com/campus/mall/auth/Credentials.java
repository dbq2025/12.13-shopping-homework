package com.campus.mall.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Locale;

public record Credentials(@NotBlank @Email @Size(max = 254) String email,
                          @NotNull String password,
                          @NotBlank String captchaId,
                          @NotBlank String captchaCode) {
    public Credentials {
        if (email != null) email = email.strip().toLowerCase(Locale.ROOT);
    }
}
