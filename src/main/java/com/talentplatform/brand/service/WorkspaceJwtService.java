package com.talentplatform.brand.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class WorkspaceJwtService {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};
    private static final long EXPIRY_SECONDS = 86400L; // 24 hours

    private final byte[] secretBytes;

    public WorkspaceJwtService(@Value("${app.jwt.secret:EW_BRAND_WORKSPACE_HS256_DEV_SECRET_KEY_2026_CHANGE_IN_PROD}") String secret) {
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
    }

    public String issueToken(Long userId, String email, Long brandId, String workspaceRole) {
        long now = Instant.now().getEpochSecond();
        Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sub", String.valueOf(userId));
        payload.put("email", email);
        payload.put("brandId", brandId);
        payload.put("workspaceRole", workspaceRole);
        payload.put("iat", now);
        payload.put("exp", now + EXPIRY_SECONDS);
        try {
            String h = b64Url(MAPPER.writeValueAsBytes(header));
            String p = b64Url(MAPPER.writeValueAsBytes(payload));
            String sig = sign(h + "." + p);
            return h + "." + p + "." + sig;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to issue workspace JWT", e);
        }
    }

    public Optional<Long> parseUserId(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        String[] parts = token.trim().split("\\.");
        if (parts.length != 3) return Optional.empty();
        try {
            String expectedSig = sign(parts[0] + "." + parts[1]);
            if (!MessageDigest.isEqual(expectedSig.getBytes(StandardCharsets.UTF_8), parts[2].getBytes(StandardCharsets.UTF_8))) {
                return Optional.empty();
            }
            byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[1]);
            Map<String, Object> claims = MAPPER.readValue(payloadBytes, MAP_TYPE);
            Object expObj = claims.get("exp");
            if (expObj instanceof Number n && Instant.now().getEpochSecond() > n.longValue()) {
                return Optional.empty();
            }
            Object sub = claims.get("sub");
            if (sub == null) return Optional.empty();
            return Optional.of(Long.parseLong(String.valueOf(sub)));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private String sign(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
        return b64Url(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }

    private static String b64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
