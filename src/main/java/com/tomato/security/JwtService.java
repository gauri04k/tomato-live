package com.tomato.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Date;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class JwtService {

    @Value("${app.jwt.secret}")
    private String secret;

    @Value("${app.jwt.expiration:86400000}")
    private long expiration;

    private final ObjectMapper mapper;

    public JwtService(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    private byte[] sign(String value) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(
                secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(String email, String role) {
        try {
            if (secret == null || secret.length() < 32) {
                throw new IllegalStateException(
                        "JWT_SECRET must contain at least 32 characters");
            }

            String header = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(
                            "{\"alg\":\"HS256\",\"typ\":\"JWT\"}"
                                    .getBytes(StandardCharsets.UTF_8));

            long expiry = System.currentTimeMillis() + expiration;

            String payloadJson = mapper.writeValueAsString(
                    java.util.Map.of(
                            "sub", email,
                            "role", role,
                            "exp", expiry / 1000
                    ));

            String payload = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(
                            payloadJson.getBytes(StandardCharsets.UTF_8));

            String unsigned = header + "." + payload;

            String signature = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(sign(unsigned));

            return unsigned + "." + signature;

        } catch (Exception e) {
            throw new IllegalStateException("JWT generation failed", e);
        }
    }

    public JsonNode validateToken(String token) {
        try {
            String[] parts = token.split("\\.");

            if (parts.length != 3) {
                return null;
            }

            String unsigned = parts[0] + "." + parts[1];

            byte[] expected = sign(unsigned);
            byte[] actual = Base64.getUrlDecoder().decode(parts[2]);

            if (!MessageDigest.isEqual(expected, actual)) {
                return null;
            }

            JsonNode payload = mapper.readTree(
                    Base64.getUrlDecoder().decode(parts[1]));

            if (!payload.hasNonNull("sub")
                    || !payload.hasNonNull("role")
                    || !payload.hasNonNull("exp")) {
                return null;
            }

            if (payload.get("exp").asLong() * 1000
                    <= System.currentTimeMillis()) {
                return null;
            }

            return payload;

        } catch (Exception e) {
            return null;
        }
    }
}
