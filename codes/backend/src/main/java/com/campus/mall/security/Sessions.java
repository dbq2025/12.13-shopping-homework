package com.campus.mall.security;

import com.campus.mall.common.ApiException;
import com.campus.mall.user.User;
import com.campus.mall.user.UserMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class Sessions {
    private static final Duration TTL = Duration.ofHours(2);
    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final StringRedisTemplate redis;
    private final UserMapper users;

    public record Session(String token, OffsetDateTime expiresAt, User user) {}
    public record Principal(User user, String sessionId) {}

    public Sessions(@Value("${mall.jwt-secret}") String secret, StringRedisTemplate redis, UserMapper users) {
        var key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        if (key.getEncoded().length < 32) throw new IllegalStateException("JWT_SECRET 至少 32 字节");
        encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        this.redis = redis;
        this.users = users;
    }

    // 每个用户一个有序集合，成员为独立会话 ID，分值为过期秒数。
    public Session issue(User user) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant expires = now.plus(TTL);
        String id = UUID.randomUUID().toString();
        var claims = JwtClaimsSet.builder().subject(user.id()).id(id).claim("role", user.role())
                .issuedAt(now).expiresAt(expires).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        String key = "sessions:" + user.id();
        redis.opsForZSet().removeRangeByScore(key, 0, now.getEpochSecond());
        redis.opsForZSet().add(key, id, expires.getEpochSecond());
        redis.expire(key, TTL);
        return new Session(token, expires.atOffset(ZoneOffset.ofHours(8)), user);
    }

    public Principal verify(String token) {
        Jwt jwt;
        try {
            jwt = decoder.decode(token);
        } catch (JwtException | IllegalArgumentException e) {
            throw ApiException.unauthorized();
        }
        if (jwt.getExpiresAt() == null || !jwt.getExpiresAt().isAfter(Instant.now())
                || jwt.getId() == null || jwt.getSubject() == null || !jwt.getSubject().matches("[1-9][0-9]{0,18}")) {
            throw ApiException.unauthorized();
        }
        long userId;
        try {
            userId = Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException e) {
            throw ApiException.unauthorized();
        }
        User user = users.findUser(userId);
        if (user == null || !user.role().equals(jwt.getClaimAsString("role"))) throw ApiException.unauthorized();
        user.requireEnabled();
        if (redis.opsForZSet().score("sessions:" + user.id(), jwt.getId()) == null) {
            throw ApiException.unauthorized();
        }
        return new Principal(user, jwt.getId());
    }

    public void logout(Principal principal) {
        redis.opsForZSet().remove("sessions:" + principal.user().id(), principal.sessionId());
    }

    public void revokeAll(long id) {
        redis.delete("sessions:" + id);
    }
}
