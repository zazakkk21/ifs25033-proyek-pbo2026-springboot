package org.delcom.ifs25033springbootkepanitiaan.domain.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EntityNotFoundExceptionTests {

    @Test
    void defaultConstructorUsesUserEntityNameInMessage() {
        EntityNotFoundException exception = new EntityNotFoundException(5);

        assertEquals(5, exception.getId());
        assertEquals("Pengguna dengan ID 5 tidak ditemukan.", exception.getMessage());
    }

    @Test
    void namedConstructorUsesEntityNameInMessage() {
        EntityNotFoundException exception = new EntityNotFoundException("Acara", 8);

        assertEquals(8, exception.getId());
        assertEquals("Acara dengan ID 8 tidak ditemukan.", exception.getMessage());
    }
}
