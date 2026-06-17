package com.spacebook.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
public class OtpService {

    private static final Logger log = LoggerFactory.getLogger(OtpService.class);

    private final StringRedisTemplate redisTemplate;
    private final RestTemplate restTemplate;
    private final boolean devMode;
    private final long expirySeconds;
    private final int otpLength;
    private final String msg91AuthKey;
    private final String msg91TemplateId;

    // Fallback in case Redis is not running or throws connection exceptions
    private final ConcurrentHashMap<String, OtpData> inMemoryOtpStore = new ConcurrentHashMap<>();

    private static class OtpData {
        final String code;
        final long expiresAt;

        OtpData(String code, long expirySeconds) {
            this.code = code;
            this.expiresAt = System.currentTimeMillis() + (expirySeconds * 1000);
        }

        boolean isExpired() {
            return System.currentTimeMillis() > expiresAt;
        }
    }

    public OtpService(
            StringRedisTemplate redisTemplate,
            RestTemplate restTemplate,
            @Value("${spacebook.otp.dev-mode:true}") boolean devMode,
            @Value("${spacebook.otp.expiry-seconds:300}") long expirySeconds,
            @Value("${spacebook.otp.length:6}") int otpLength,
            @Value("${spacebook.msg91.auth-key:}") String msg91AuthKey,
            @Value("${spacebook.msg91.template-id:}") String msg91TemplateId) {
        this.redisTemplate = redisTemplate;
        this.restTemplate = restTemplate;
        this.devMode = devMode;
        this.expirySeconds = expirySeconds;
        this.otpLength = otpLength;
        this.msg91AuthKey = msg91AuthKey;
        this.msg91TemplateId = msg91TemplateId;
    }

    public String sendOtp(String phone) {
        if (devMode) {
            storeOtp(phone, "123456");
            return "123456";
        }

        String otp = generateNumericOtp(otpLength);
        storeOtp(phone, otp);
        sendViaMsg91(phone, otp);
        return otp;
    }

    public boolean verifyOtp(String phone, String code) {
        if (devMode && "123456".equals(code)) {
            return true;
        }

        String stored = getStoredOtp(phone);
        if (stored == null) {
            return false;
        }

        boolean isValid = stored.equals(code);
        if (isValid) {
            clearOtp(phone);
        }
        return isValid;
    }

    private void storeOtp(String phone, String otp) {
        try {
            redisTemplate.opsForValue().set("otp:" + phone, otp, expirySeconds, TimeUnit.SECONDS);
        } catch (Exception ex) {
            inMemoryOtpStore.put(phone, new OtpData(otp, expirySeconds));
        }
    }

    private String getStoredOtp(String phone) {
        try {
            return redisTemplate.opsForValue().get("otp:" + phone);
        } catch (Exception ex) {
            OtpData data = inMemoryOtpStore.get(phone);
            if (data == null) return null;
            if (data.isExpired()) {
                inMemoryOtpStore.remove(phone);
                return null;
            }
            return data.code;
        }
    }

    private void clearOtp(String phone) {
        try {
            redisTemplate.delete("otp:" + phone);
        } catch (Exception ex) {
            inMemoryOtpStore.remove(phone);
        }
    }

    private void sendViaMsg91(String phone, String otp) {
        if (msg91AuthKey == null || msg91AuthKey.isBlank()) {
            log.warn("MSG91 auth key not configured — OTP not sent via SMS");
            return;
        }
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("authkey", msg91AuthKey);

            Map<String, String> body = Map.of(
                    "template_id", msg91TemplateId,
                    "mobile", "91" + phone,
                    "otp", otp
            );

            restTemplate.postForObject(
                    "https://api.msg91.com/api/v5/otp",
                    new HttpEntity<>(body, headers),
                    String.class
            );
        } catch (Exception ex) {
            log.error("MSG91 OTP delivery failed for phone {}: {}", phone, ex.getMessage());
        }
    }

    private String generateNumericOtp(int length) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append((int) (Math.random() * 10));
        }
        return sb.toString();
    }
}
