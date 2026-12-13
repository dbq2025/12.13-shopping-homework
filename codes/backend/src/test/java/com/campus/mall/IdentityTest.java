package com.campus.mall;

import com.campus.mall.user.UserMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class IdentityTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired StringRedisTemplate redis;
    @Autowired UserMapper users;
    @Autowired BCryptPasswordEncoder bcrypt;

    private final String email = UUID.randomUUID() + "@example.invalid";
    private final String password = UUID.randomUUID().toString();

    private JsonNode check(MockHttpServletRequestBuilder request, int code) throws Exception {
        var response = mvc.perform(request).andReturn().getResponse();
        assertEquals(code == 0 ? 200 : code / 100, response.getStatus());
        var result = json.readTree(response.getContentAsByteArray());
        assertEquals(code, result.get("code").intValue());
        if (code != 0) assertTrue(result.get("data").isNull());
        return result.get("data");
    }

    private Map<String, Object> credentials() throws Exception {
        var data = check(get("/api/auth/captcha"), 0);
        assertTrue(data.get("image").asText().startsWith("data:image/png;base64,"));
        assertEquals(120, data.get("expiresIn").asInt());
        String id = data.get("captchaId").asText();
        String answer = redis.opsForValue().get("captcha:" + id);
        assertNotNull(answer);
        return new HashMap<>(Map.of("email", email, "password", password, "captchaId", id, "captchaCode", answer));
    }

    private JsonNode submit(String action, Map<String, Object> body, int code) throws Exception {
        return check(post("/api/auth/" + action).contentType("application/json")
                .content(json.writeValueAsBytes(body)), code);
    }

    @Test
    void failedCaptchaCannotBeReused() throws Exception {
        var input = credentials();
        var correct = input.put("captchaCode", "wrong");
        submit("register", input, 40002);
        input.put("captchaCode", correct);
        submit("register", input, 40002);
        assertNull(users.findAccount(email));
    }

    @Test
    void enforcesByteLengthAndFieldTypes() throws Exception {
        var input = credentials();
        input.put("password", 12345678);
        submit("register", input, 40001);
        input.put("password", "字".repeat(22));
        submit("register", input, 40001);
        var valid = credentials();
        valid.put("password", "字".repeat(21) + "1");
        submit("register", valid, 0);
    }

    @Test
    void normalizedEmailHasOneProfileAndHashedPassword() throws Exception {
        var input = credentials();
        input.put("email", "  " + email.toUpperCase(java.util.Locale.ROOT) + " ");
        var user = submit("register", input, 0);
        assertTrue(user.get("id").isTextual());
        assertEquals(email.substring(0, 32), user.get("nickname").asText());
        assertFalse(user.has("passwordHash"));
        var account = users.findAccount(email);
        assertTrue(bcrypt.matches(password, account.passwordHash));
        assertEquals(user.get("id").asText(), users.findUser(account.id).id());
        submit("register", credentials(), 40901);
    }

    @Test
    void sessionAndRoleBoundaries() throws Exception {
        submit("register", credentials(), 0);
        var session = submit("login", credentials(), 0);
        assertEquals(28800, OffsetDateTime.parse(session.get("expiresAt").asText()).getOffset().getTotalSeconds());
        String bearer = "Bearer " + session.get("token").asText();
        check(get("/api/admin/users"), 40102);
        check(get("/api/admin/users").header("Authorization", bearer), 40301);
        check(get("/api/users/me").header("Authorization", bearer), 0);
        check(post("/api/auth/logout").header("Authorization", bearer), 0);
        check(get("/api/users/me").header("Authorization", bearer), 40102);
    }
}
