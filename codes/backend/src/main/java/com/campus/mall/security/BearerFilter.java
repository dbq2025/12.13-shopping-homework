package com.campus.mall.security;

import com.campus.mall.common.ApiException;
import com.campus.mall.support.Support;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Set;

final class BearerFilter extends OncePerRequestFilter {
    static final String CHAT = "/api/assistant/chat";
    static final Set<String> PUBLIC = Set.of("/api/auth/captcha", "/api/auth/login",
            "/api/auth/register", "/api/admin/auth/login");
    private final Sessions sessions;
    private final ObjectMapper json;

    BearerFilter(Sessions sessions, ObjectMapper json) {
        this.sessions = sessions;
        this.json = json;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return PUBLIC.contains(request.getServletPath())
                || ("POST".equals(request.getMethod()) && (CHAT.equals(request.getServletPath())
                    || Support.FAQ_PATH.equals(request.getServletPath())));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                var principal = sessions.verify(header.substring(7));
                var role = new SimpleGrantedAuthority("ROLE_" + principal.user().role());
                SecurityContextHolder.getContext().setAuthentication(
                        UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of(role)));
            } catch (ApiException e) {
                SecurityConfig.write(json, response, e);
                return;
            } catch (RuntimeException e) {
                SecurityConfig.write(json, response, new ApiException(50001, "系统异常"));
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
