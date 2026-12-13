package com.campus.mall.user;

import com.campus.mall.common.ApiException;

public record User(String id, String email, String role, String status, String nickname, String phone) {
    public void requireEnabled() {
        if ("DISABLED".equals(status)) {
            throw new ApiException(40302, "账号已禁用");
        }
    }
}
