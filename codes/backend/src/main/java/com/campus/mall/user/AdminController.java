package com.campus.mall.user;

import com.campus.mall.auth.AuthService;
import com.campus.mall.auth.Credentials;
import com.campus.mall.common.ApiException;
import com.campus.mall.common.Result;
import com.campus.mall.security.Sessions;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AuthService auth;
    private final UserService users;

    public AdminController(AuthService auth, UserService users) {
        this.auth = auth;
        this.users = users;
    }

    @PostMapping("/auth/login")
    public Result<Sessions.Session> login(@Valid @RequestBody Credentials input) {
        return Result.ok(auth.login(input, "ADMIN"));
    }

    @GetMapping("/users")
    public Result<UserService.UserPage> list(@RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "20") int size,
                                             @RequestParam(defaultValue = "") String keyword,
                                             @RequestParam(required = false) UserService.Status status) {
        return Result.ok(users.list(page, size, keyword, status));
    }

    @PatchMapping("/users/{id}")
    public Result<User> edit(@PathVariable long id, @RequestBody JsonNode body) {
        if (id <= 0) throw ApiException.invalid();
        return Result.ok(users.update(id, body, true));
    }
}
