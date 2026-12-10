package org.delcom.ifs25033springbootkepanitiaan.domain;

import java.time.Instant;
import java.util.OptionalInt;

/**
 * Kontrak penerbitan dan pemeriksaan token sesi.
 */
public interface SessionTokenService {
    String issue(int userId, Instant expiresAt);

    OptionalInt verify(String token, Instant now);
}
