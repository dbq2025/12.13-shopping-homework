package com.campus.mall.file;

import com.campus.mall.common.ApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.io.OutputStream;

@Component
public class UploadSizeFilter extends OncePerRequestFilter {
    private final long maxBytes;
    private final ObjectMapper json;

    UploadSizeFilter(@Value("${spring.servlet.multipart.max-request-size}") DataSize limit, ObjectMapper json) {
        this.maxBytes = limit.toBytes();
        this.json = json;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"/api/admin/files/images".equals(request.getServletPath())
                || !"POST".equals(request.getMethod()) || request.getContentLengthLong() <= maxBytes;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        // 大请求在解析前被拒绝时，开发代理可能仍在发送。流式丢弃请求体，避免提前断开。
        request.getInputStream().transferTo(OutputStream.nullOutputStream());
        response.setStatus(413);
        response.setContentType("application/json;charset=UTF-8");
        json.writeValue(response.getOutputStream(), new ApiException(41301,"上传超过大小限制").result());
    }
}
