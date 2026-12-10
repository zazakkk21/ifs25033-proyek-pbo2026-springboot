package org.delcom.ifs25033springbootkepanitiaan.adapter.security;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import javax.crypto.Mac;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

class HmacSessionTokenServiceTests {
    private static final Instant NOW = Instant.parse("2026-12-09T00:00:00Z");
    private static final byte[] SECRET = "a-test-secret-longer-than-32-characters".getBytes();

    @Test
    void requiresAtLeast32SecretBytes() {
        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class, () -> new HmacSessionTokenService(null)
        );
        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class, () -> new HmacSessionTokenService(new byte[31])
        );
    }

    @Test
    void issuesAndVerifiesSignedToken() {
        HmacSessionTokenService service = new HmacSessionTokenService(SECRET);

        String token = service.issue(42, NOW.plusSeconds(600));

        assertTrue(token.startsWith("v1.42."));
        assertEquals(OptionalInt.of(42), service.verify(token, NOW));
    }

    @Test
    void rejectsModifiedUserIdAndModifiedSignature() {
        HmacSessionTokenService service = new HmacSessionTokenService(SECRET);
        String token = service.issue(42, NOW.plusSeconds(600));
        String[] parts = token.split("\\.");
        parts[1] = "43";
        assertTrue(service.verify(String.join(".", parts), NOW).isEmpty());

        parts = token.split("\\.");
        byte[] signature = Base64.getUrlDecoder().decode(parts[3]);
        signature[0] ^= 1;
        parts[3] = Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
        assertTrue(service.verify(String.join(".", parts), NOW).isEmpty());
    }

    @Test
    void rejectsExpiredTokenAtAndAfterExpiryBoundary() {
        HmacSessionTokenService service = new HmacSessionTokenService(SECRET);
        Instant expiresAt = NOW.plusSeconds(600);
        String token = service.issue(42, expiresAt);

        assertTrue(service.verify(token, expiresAt.minusSeconds(1)).isPresent());
        assertTrue(service.verify(token, expiresAt).isEmpty());
        assertTrue(service.verify(token, expiresAt.plusNanos(1)).isEmpty());
    }

    @Test
    void rejectsTokenSignedByDifferentSecret() {
        HmacSessionTokenService issuer = new HmacSessionTokenService(SECRET);
        HmacSessionTokenService other = new HmacSessionTokenService(
                "another-test-secret-longer-than-32-characters".getBytes()
        );

        assertTrue(other.verify(issuer.issue(42, NOW.plusSeconds(600)), NOW).isEmpty());
    }

    @Test
    void rejectsMalformedVersionsPartsNumbersAndBase64() {
        HmacSessionTokenService service = new HmacSessionTokenService(SECRET);

        assertRejected(service, "v1.1.9999999999");
        assertRejected(service, "v1.1.9999999999.signature.extra");
        assertRejected(service, "v2.1.9999999999.AA");
        assertRejected(service, "v1.not-a-number.9999999999.AA");
        assertRejected(service, "v1.1.not-a-number.AA");
        assertRejected(service, "v1.1.9999999999.%%%");
        assertRejected(service, "v1.0.9999999999.AA");
    }

    @Test
    void returnsEmptyForNullEmptyOrMissingTime() {
        HmacSessionTokenService service = new HmacSessionTokenService(SECRET);

        assertTrue(service.verify(null, NOW).isEmpty());
        assertTrue(service.verify("", NOW).isEmpty());
        assertTrue(service.verify("v1.1.9999999999.AA", null).isEmpty());
    }

    @Test
    void returnsEmptyInsteadOfThrowingIfHmacProviderIsUnavailable() throws Exception {
        HmacSessionTokenService service = new HmacSessionTokenService(SECRET);
        String token = service.issue(42, NOW.plusSeconds(600));

        try (MockedStatic<Mac> mac = mockStatic(Mac.class)) {
            mac.when(() -> Mac.getInstance("HmacSHA256"))
                    .thenThrow(new NoSuchAlgorithmException("unavailable"));

            assertTrue(service.verify(token, NOW).isEmpty());
        }
    }

    private static void assertRejected(HmacSessionTokenService service, String token) {
        assertTrue(service.verify(token, NOW).isEmpty());
    }
}
