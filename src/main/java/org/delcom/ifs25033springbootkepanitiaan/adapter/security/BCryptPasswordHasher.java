package org.delcom.ifs25033springbootkepanitiaan.adapter.security;

import org.delcom.ifs25033springbootkepanitiaan.domain.PasswordHasher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Implementasi hash password BCrypt untuk aplikasi.
 */
public class BCryptPasswordHasher implements PasswordHasher {
    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    @Override
    public String hash(String rawPassword) {
        return ENCODER.encode(rawPassword);
    }

    @Override
    public boolean matches(String rawPassword, String passwordHash) {
        return ENCODER.matches(rawPassword, passwordHash);
    }
}
