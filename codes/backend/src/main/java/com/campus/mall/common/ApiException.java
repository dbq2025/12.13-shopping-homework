package com.campus.mall.common;

public class ApiException extends RuntimeException {
    private final int code;

    public ApiException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int status() {
        return code / 100;
    }

    public Result<Void> result() {
        return new Result<>(code, getMessage(), null);
    }

    public static ApiException invalid() {
        return new ApiException(40001, "参数错误");
    }

    public static ApiException unauthorized() {
        return new ApiException(40102, "请重新登录");
    }
}
