package org.delcom.ifs25033springbootkepanitiaan.domain.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DomainExceptionTests {

    @Test
    void messageConstructorCreatesCheckedExceptionWithoutCause() {
        DomainException exception = new DomainException("Kesalahan domain");

        assertEquals("Kesalahan domain", exception.getMessage());
        assertNull(exception.getCause());
        assertTrue(Exception.class.isAssignableFrom(DomainException.class));
    }

    @Test
    void messageAndCauseConstructorPreservesBothValues() {
        Throwable cause = new IllegalArgumentException("sebab");
        DomainException exception = new DomainException("Kesalahan domain", cause);

        assertEquals("Kesalahan domain", exception.getMessage());
        assertSame(cause, exception.getCause());
    }
}
