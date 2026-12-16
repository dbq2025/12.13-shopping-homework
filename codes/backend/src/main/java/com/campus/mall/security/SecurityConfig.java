package com.campus.mall.security;

import com.campus.mall.common.ApiException;
import com.campus.mall.support.Support;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.util.List;

@Configuration
public class SecurityConfig {
    @Bean
    BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain chain(HttpSecurity http, ObjectMapper json, Sessions sessions) throws Exception {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of("http://localhost:5173", "http://127.0.0.1:5173"));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return http.cors(c -> c.configurationSource(source))
                .csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .logout(l -> l.disable())
                .addFilterBefore(new BearerFilter(sessions, json), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(a -> a
                        .requestMatchers(BearerFilter.PUBLIC.toArray(String[]::new)).permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.POST, BearerFilter.CHAT, Support.FAQ_PATH).permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/uploads/**", "/api/categories",
                                "/api/home", "/api/products", "/api/products/*").permitAll()
                        .requestMatchers("/api/favorites/**", "/api/cart/**", "/api/orders/**", "/api/support/orders/**").hasRole("USER")
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(h -> h
                        .authenticationEntryPoint((req, res, e) -> write(json, res, ApiException.unauthorized()))
                        .accessDeniedHandler((req, res, e) -> write(json, res, new ApiException(40301, "无权访问"))))
                .build();
    }

    static void write(ObjectMapper json, HttpServletResponse response, ApiException e) throws IOException {
        response.setStatus(e.status());
        response.setContentType("application/json;charset=UTF-8");
        json.writeValue(response.getOutputStream(), e.result());
    }
}
