package org.delcom.ifs25033springbootkepanitiaan.adapter.repository;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SchemaInitializerTests extends JdbcRepositoryTestSupport {

    @Test
    void initializesSchemaMoreThanOnce() {
        assertDoesNotThrow(() -> SchemaInitializer.initialize(dataSource));
        assertDoesNotThrow(() -> SchemaInitializer.initialize(dataSource));
    }

    @Test
    void wrapsSqlExceptionWithExistingDatabaseMessage() throws Exception {
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> SchemaInitializer.initialize(failingDataSource())
        );

        assertTrue(exception.getMessage().startsWith("Gagal menginisialisasi schema database:"));
    }

    @Test
    void privateConstructorCanBeInvoked() throws Exception {
        Constructor<SchemaInitializer> constructor = SchemaInitializer.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        assertEquals(SchemaInitializer.class, constructor.newInstance().getClass());
    }
}
