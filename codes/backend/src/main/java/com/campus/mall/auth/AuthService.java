package com.campus.mall.auth;

import com.campus.mall.common.ApiException;
import com.campus.mall.security.Sessions;
import com.campus.mall.user.Account;
import com.campus.mall.user.User;
import com.campus.mall.user.UserMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Service
public class AuthService {
    private final UserMapper users;
    private final BCryptPasswordEncoder passwords;
    private final CaptchaService captcha;
    private final Sessions sessions;

    public AuthService(UserMapper users, BCryptPasswordEncoder passwords, CaptchaService captcha, Sessions sessions) {
        this.users = users;
        this.passwords = passwords;
        this.captcha = captcha;
        this.sessions = sessions;
    }

    @Transactional
    public User register(Credentials input) {
        captcha.consume(input.captchaId(), input.captchaCode());
        String email = input.email();
        String prefix = email.substring(0, email.indexOf('@'));
        int end = prefix.offsetByCodePoints(0, Math.min(32, prefix.codePointCount(0, prefix.length())));
        return create(email, input.password(), "USER", prefix.substring(0, end));
    }

    User create(String email, String password, String role, String nickname) {
        int length = password.getBytes(StandardCharsets.UTF_8).length;
        if (length < 8 || length > 64) throw new ApiException(40001, "密码长度须为 8–64 个 UTF-8 字节");
        var account = new Account();
        account.email = email;
        account.role = role;
        account.passwordHash = passwords.encode(password);
        try {
            users.insert(account);
        } catch (DuplicateKeyException e) {
            throw new ApiException(40901, "邮箱已注册");
        }
        users.addProfile(account.id, nickname);
        return users.findUser(account.id);
    }

    @Transactional
    public Sessions.Session login(Credentials input, String role) {
        captcha.consume(input.captchaId(), input.captchaCode());
        Account account = users.findAccount(input.email());
        if (account == null || !role.equals(account.role)
                || input.password().getBytes(StandardCharsets.UTF_8).length > 64
                || !passwords.matches(input.password(), account.passwordHash)) {
            throw new ApiException(40101, "账号或密码不匹配");
        }
        // 与禁用共用行锁，防止撤销全部会话后又签发旧登录请求。
        User user = users.lockUser(account.id);
        user.requireEnabled();
        return sessions.issue(user);
    }
}
