package com.trae.pinguan.service;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import javax.imageio.ImageIO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Slf4j
@Service
public class CaptchaService {
    private static final int WIDTH = 160;
    private static final int HEIGHT = 48;
    private static final int CODE_LEN = 4;
    private static final long TTL_MS = 5 * 60 * 1000L;
    private static final char[] CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private final ConcurrentHashMap<String, CaptchaEntry> store = new ConcurrentHashMap<>();

    public Map<String, String> create() {
        cleanup();
        String code = randomCode();
        String key = UUID.randomUUID().toString().replace("-", "");
        store.put(key, new CaptchaEntry(code.toLowerCase(), System.currentTimeMillis() + TTL_MS));
        Map<String, String> result = new HashMap<>();
        result.put("captchaKey", key);
        result.put("captchaImage", "data:image/png;base64," + toBase64Png(code));
        return result;
    }

    public void validate(String captchaKey, String captchaCode) {
        if (!StringUtils.hasText(captchaKey) || !StringUtils.hasText(captchaCode)) {
            throw new IllegalArgumentException("请输入验证码");
        }
        CaptchaEntry entry = store.remove(captchaKey.trim());
        if (entry == null || entry.expireAt < System.currentTimeMillis()) {
            throw new IllegalArgumentException("验证码已过期，请刷新");
        }
        if (!entry.code.equalsIgnoreCase(captchaCode.trim())) {
            throw new IllegalArgumentException("验证码错误");
        }
    }

    private void cleanup() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, CaptchaEntry>> it = store.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue().expireAt < now) {
                it.remove();
            }
        }
    }

    private String randomCode() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        StringBuilder sb = new StringBuilder(CODE_LEN);
        for (int i = 0; i < CODE_LEN; i++) {
            sb.append(CHARS[r.nextInt(CHARS.length)]);
        }
        return sb.toString();
    }

    private String toBase64Png(String code) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            ThreadLocalRandom r = ThreadLocalRandom.current();
            g.setColor(new Color(247, 250, 253));
            g.fillRect(0, 0, WIDTH, HEIGHT);
            for (int i = 0; i < 6; i++) {
                g.setColor(new Color(r.nextInt(160) + 60, r.nextInt(160) + 60, r.nextInt(160) + 60, 90));
                g.drawLine(r.nextInt(WIDTH), r.nextInt(HEIGHT), r.nextInt(WIDTH), r.nextInt(HEIGHT));
            }
            g.setFont(new Font("Arial", Font.BOLD, 26));
            FontMetrics fm = g.getFontMetrics();
            int slot = WIDTH / CODE_LEN;
            int baseline = (HEIGHT + fm.getAscent() - fm.getDescent()) / 2;
            for (int i = 0; i < code.length(); i++) {
                String ch = String.valueOf(code.charAt(i));
                int cx = slot * i + (slot - fm.charWidth(code.charAt(i))) / 2;
                int cy = Math.min(HEIGHT - 6, Math.max(fm.getAscent() + 2, baseline + r.nextInt(7) - 3));
                g.setColor(new Color(40 + r.nextInt(70), 60 + r.nextInt(50), 80 + r.nextInt(40)));
                g.drawString(ch, cx, cy);
            }
        } finally {
            g.dispose();
        }
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", baos);
            return Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (IOException e) {
            log.error("生成验证码失败", e);
            throw new IllegalArgumentException("验证码生成失败");
        }
    }

    private static final class CaptchaEntry {
        private final String code;
        private final long expireAt;

        private CaptchaEntry(String code, long expireAt) {
            this.code = code;
            this.expireAt = expireAt;
        }
    }
}
