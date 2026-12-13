package com.campus.mall.auth;

import com.campus.mall.common.Result;
import com.campus.mall.security.Sessions;
import com.campus.mall.user.User;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    private final Sessions sessions;

    public AuthController(AuthService auth, Sessions sessions) {
        this.auth = auth;
        this.sessions = sessions;
    }

    @PostMapping("/register")
    public Result<User> register(@Valid @RequestBody Credentials input) {
        return Result.ok(auth.register(input));
    }

    @PostMapping("/login")
    public Result<Sessions.Session> login(@Valid @RequestBody Credentials input) {
        return Result.ok(auth.login(input, "USER"));
    }

    @PostMapping("/logout")
    public Result<Void> logout(@AuthenticationPrincipal Sessions.Principal principal) {
        sessions.logout(principal);
        return Result.ok(null);
    }
}
