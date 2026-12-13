package com.campus.mall.user;

import com.campus.mall.common.Result;
import com.campus.mall.security.Sessions;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService users;

    public UserController(UserService users) {
        this.users = users;
    }

    @PutMapping("/me")
    public Result<User> update(@AuthenticationPrincipal Sessions.Principal principal, @RequestBody JsonNode body) {
        return Result.ok(users.update(Long.parseLong(principal.user().id()), body, false));
    }

    @GetMapping("/me")
    public Result<User> me(@AuthenticationPrincipal Sessions.Principal principal) {
        return Result.ok(principal.user());
    }
}
