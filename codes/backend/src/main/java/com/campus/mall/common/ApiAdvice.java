package com.campus.mall.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class ApiAdvice {
    private static final Logger log = LoggerFactory.getLogger(ApiAdvice.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Result<Void>> error(ApiException e) {
        return ResponseEntity.status(e.status()).body(e.result());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handle(Exception e) {
        if (e instanceof org.springframework.web.multipart.MultipartException) {
            return error(new ApiException(41301, "图片超限或上传解析失败"));
        }
        if (e instanceof org.springframework.dao.DataIntegrityViolationException) {
            return error(new ApiException(40901, "数据重复或被引用"));
        }
        if (e instanceof NoResourceFoundException) {
            return error(new ApiException(40401, "资源不存在"));
        }
        if (e instanceof HttpMessageNotReadableException || e instanceof MethodArgumentTypeMismatchException
                || e instanceof ErrorResponse response && response.getStatusCode().is4xxClientError()) {
            return error(ApiException.invalid());
        }
        log.error("Request failed: {}", e.getClass().getName());
        return error(new ApiException(50001, "系统异常"));
    }
}
