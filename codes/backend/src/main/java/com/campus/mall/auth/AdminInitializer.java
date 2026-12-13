package com.campus.mall.auth;

import com.campus.mall.user.UserMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Component
public class AdminInitializer implements ApplicationRunner {
    private final AuthService auth;
    private final UserMapper users;
    private final String email;
    private final String password;

    public AdminInitializer(AuthService auth, UserMapper users,
                            @Value("${mall.admin-email}") String email,
                            @Value("${mall.admin-password}") String password) {
        this.auth = auth;
        this.users = users;
        this.email = email.strip().toLowerCase(Locale.ROOT);
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.hasAdmin()) return;
        if (users.findAccount(email) != null) throw new IllegalStateException("管理员邮箱已被占用");
        auth.create(email, password, "ADMIN", "商城管理员");
    }
}
