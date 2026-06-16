package com.spacebook.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
public class OtpService {

    private final StringRedisTemplate redisTemplate;
    private final boolean devMode;
    private final long expirySeconds;
    private final int otpLength;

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
            @Value("${spacebook.otp.dev-mode:true}") boolean devMode,
            @Value("${spacebook.otp.expiry-seconds:300}") long expirySeconds,
            @Value("${spacebook.otp.length:6}") int otpLength) {
        this.redisTemplate = redisTemplate;
        this.devMode = devMode;
        this.expirySeconds = expirySeconds;
        this.otpLength = otpLength;
    }

    public String sendOtp(String phone) {
        if (devMode) {
            storeOtp(phone, "123456");
            return "123456";
        }

        String otp = generateNumericOtp(otpLength);
        storeOtp(phone, otp);

        // Note: Integration with real SMS/WhatsApp gateway (e.g. MSG91, Twilio) would go here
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

    private String generateNumericOtp(int length) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append((int) (Math.random() * 10));
        }
        return sb.toString();
    }
}
