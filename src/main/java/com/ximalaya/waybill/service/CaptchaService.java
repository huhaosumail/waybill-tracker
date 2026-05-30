package com.ximalaya.waybill.service;

import org.springframework.stereotype.Service;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;

@Service
public class CaptchaService {

    private static final int WIDTH = 120;
    private static final int HEIGHT = 40;
    private static final int EXPIRE_MS = 5 * 60 * 1000;
    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final Random random = new Random();
    private final Map<String, CaptchaEntry> store = new ConcurrentHashMap<>();

    public CaptchaResult generate() {
        String code = randomCode(4);
        String token = randomToken();
        store.put(token, new CaptchaEntry(code.toLowerCase(), System.currentTimeMillis()));
        cleanupExpired();
        return new CaptchaResult(token, toBase64Png(code));
    }

    public boolean verify(String token, String input) {
        if (token == null || input == null) {
            return false;
        }
        CaptchaEntry entry = store.remove(token);
        if (entry == null) {
            return false;
        }
        if (System.currentTimeMillis() - entry.createdAt > EXPIRE_MS) {
            return false;
        }
        return entry.code.equals(input.trim().toLowerCase());
    }

    private String randomCode(int len) {
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        return sb.toString();
    }

    private String randomToken() {
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String toBase64Png(String code) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(new Color(245, 247, 250));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        for (int i = 0; i < 6; i++) {
            g.setColor(new Color(random.nextInt(200), random.nextInt(200), random.nextInt(200)));
            g.drawLine(random.nextInt(WIDTH), random.nextInt(HEIGHT),
                    random.nextInt(WIDTH), random.nextInt(HEIGHT));
        }

        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
        g.setColor(new Color(30, 64, 120));
        g.drawString(code, 18, 30);
        g.dispose();

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", baos);
            return Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (IOException e) {
            throw new IllegalStateException("生成验证码失败", e);
        }
    }

    private void cleanupExpired() {
        long now = System.currentTimeMillis();
        store.entrySet().removeIf(e -> now - e.getValue().createdAt > EXPIRE_MS);
    }

    public record CaptchaResult(String token, String imageBase64) {
    }

    private record CaptchaEntry(String code, long createdAt) {
    }
}
