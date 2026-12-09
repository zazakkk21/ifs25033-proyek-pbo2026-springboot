package org.delcom.ifs25033springbootkepanitiaan.domain.exception;
/**
 * Checked exception dasar untuk hierarki exception domain aplikasi.
 */
public class DomainException extends Exception {
    public DomainException(String message) {
        super(message);
    }

    public DomainException(String message, Throwable cause) {
        super(message, cause);
    }
}