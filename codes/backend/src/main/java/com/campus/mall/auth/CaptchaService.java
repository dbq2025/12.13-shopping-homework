package com.campus.mall.auth;

import com.campus.mall.common.ApiException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

@Service
public class CaptchaService {
    private static final int TTL = 120;
    private static final String PREFIX = "captcha:";
    private final SecureRandom random = new SecureRandom();
    private final StringRedisTemplate redis;

    public CaptchaService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public record Captcha(String captchaId, String image, int expiresIn) {}

    public Captcha create() throws IOException {
        String id = UUID.randomUUID().toString();
        String code = Integer.toString(1000 + random.nextInt(9000));
        String image = render(code);
        redis.opsForValue().set(PREFIX + id, code, Duration.ofSeconds(TTL));
        return new Captcha(id, image, TTL);
    }

    public void consume(String id, String code) {
        // GETDEL 保证并发请求只有一次校验机会，输错也要刷新。
        String expected = redis.opsForValue().getAndDelete(PREFIX + id);
        if (expected == null || !expected.equals(code)) {
            throw new ApiException(40002, "验证码错误或已过期");
        }
    }

    private String render(String code) throws IOException {
        var image = new BufferedImage(128, 44, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(241, 246, 255));
            g.fillRect(0, 0, 128, 44);
            g.setColor(new Color(165, 191, 230));
            for (int i = 0; i < 6; i++) {
                g.drawLine(random.nextInt(128), random.nextInt(44), random.nextInt(128), random.nextInt(44));
            }
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 32));
            g.setColor(new Color(25, 65, 138));
            for (int i = 0; i < code.length(); i++) {
                g.drawString(code.substring(i, i + 1), 12 + i * 28, 32 + random.nextInt(6));
            }
        } finally {
            g.dispose();
        }
        var out = new ByteArrayOutputStream();
        try (var stream = new MemoryCacheImageOutputStream(out)) {
            ImageIO.write(image, "png", stream);
        }
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
    }
}
