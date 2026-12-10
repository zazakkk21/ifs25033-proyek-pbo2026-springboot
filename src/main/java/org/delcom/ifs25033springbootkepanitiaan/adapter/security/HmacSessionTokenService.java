package org.delcom.ifs25033springbootkepanitiaan.adapter.security;

import org.delcom.ifs25033springbootkepanitiaan.domain.SessionTokenService;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.OptionalInt;

/**
 * Token sesi bertanda tangan HMAC-SHA256.
 */
public final class HmacSessionTokenService implements SessionTokenService {
    private static final String VERSION = "v1";
    private static final String ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final byte[] secret;

    public HmacSessionTokenService(byte[] secret) {
        if (secret == null || secret.length < 32) {
            throw new IllegalArgumentException("Rahasia token sesi harus memiliki minimal 32 byte");
        }
        this.secret = secret.clone();
    }

    @Override
    public String issue(int userId, Instant expiresAt) {
        String payload = VERSION + "." + userId + "." + expiresAt.getEpochSecond();
        return payload + "." + ENCODER.encodeToString(sign(payload));
    }

    @Override
    public OptionalInt verify(String token, Instant now) {
        if (token == null || token.isEmpty() || now == null) {
            return OptionalInt.empty();
        }

        String[] parts = token.split("\\.", -1);
        if (parts.length != 4 || !VERSION.equals(parts[0])) {
            return OptionalInt.empty();
        }

        int userId;
        long expiresAt;
        byte[] providedSignature;
        try {
            userId = Integer.parseInt(parts[1]);
            expiresAt = Long.parseLong(parts[2]);
            providedSignature = DECODER.decode(parts[3]);
        } catch (IllegalArgumentException ex) {
            return OptionalInt.empty();
        }

        if (userId <= 0 || expiresAt <= now.getEpochSecond()) {
            return OptionalInt.empty();
        }

        String payload = parts[0] + "." + parts[1] + "." + parts[2];
        byte[] expectedSignature;
        try {
            expectedSignature = sign(payload);
        } catch (IllegalStateException ex) {
            return OptionalInt.empty();
        }

        if (!MessageDigest.isEqual(expectedSignature, providedSignature)) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(userId);
    }

    private byte[] sign(String payload) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secret, ALGORITHM));
            return mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Tidak dapat membuat tanda tangan token sesi", ex);
        }
    }
}
