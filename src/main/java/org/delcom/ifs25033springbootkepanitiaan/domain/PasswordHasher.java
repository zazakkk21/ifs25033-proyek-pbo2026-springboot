package org.delcom.ifs25033springbootkepanitiaan.domain;

/**
 * Kontrak untuk membuat dan memeriksa hash password.
 */
public interface PasswordHasher {
    String hash(String rawPassword);

    boolean matches(String rawPassword, String passwordHash);
}