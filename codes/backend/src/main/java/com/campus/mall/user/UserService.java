package com.campus.mall.user;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.mall.common.ApiException;
import com.campus.mall.security.Sessions;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class UserService {
    public enum Status { ENABLED, DISABLED }
    public record UserPage(List<User> records, long total, int page, int size) {}

    private final UserMapper users;
    private final Sessions sessions;

    public UserService(UserMapper users, Sessions sessions) {
        this.users = users;
        this.sessions = sessions;
    }

    public UserPage list(int page, int size, String keyword, Status status) {
        if (page < 1 || size < 1 || size > 100) throw ApiException.invalid();
        var result = users.listUsers(new Page<>(page, size), keyword.strip(), status);
        return new UserPage(result.getRecords(), result.getTotal(), page, size);
    }

    @Transactional
    public User update(long id, JsonNode body, boolean adminEdit) {
        Set<String> allowed = adminEdit ? Set.of("nickname", "phone", "status") : Set.of("nickname", "phone");
        if (!body.isObject() || body.isEmpty() || (!adminEdit && (!body.has("nickname") || !body.has("phone")))) {
            throw ApiException.invalid();
        }
        body.fieldNames().forEachRemaining(field -> {
            if (!allowed.contains(field)) throw ApiException.invalid();
        });
        User current = users.lockUser(id);
        if (current == null || adminEdit && !"USER".equals(current.role())) {
            throw new ApiException(40401, "用户不存在");
        }
        String nickname = current.nickname();
        if (body.has("nickname")) {
            nickname = body.get("nickname").textValue();
            if (nickname == null || nickname.isBlank() || nickname.codePointCount(0, nickname.length()) > 32) {
                throw ApiException.invalid();
            }
        }
        // PATCH 省略 phone 保持原值，显式 null 清空。
        String phone = current.phone();
        if (body.has("phone")) {
            JsonNode node = body.get("phone");
            if (!node.isNull() && !node.isTextual()) throw ApiException.invalid();
            phone = node.textValue();
            if (phone != null && phone.codePointCount(0, phone.length()) > 255) throw ApiException.invalid();
        }
        if (body.has("status")) {
            String status = body.get("status").textValue();
            if (!"ENABLED".equals(status) && !"DISABLED".equals(status)) throw ApiException.invalid();
            users.updateStatus(id, status);
            if ("DISABLED".equals(status)) sessions.revokeAll(id);
        }
        users.updateProfile(id, nickname, phone);
        return users.findUser(id);
    }
}
