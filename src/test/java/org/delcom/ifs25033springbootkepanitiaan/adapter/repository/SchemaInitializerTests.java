package org.delcom.ifs25033springbootkepanitiaan.adapter.repository;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.lang.reflect.Constructor;
import java.util.Set;
import java.util.TreeSet;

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
    void createsOnlyCurrentApplicationTables() throws SQLException {
        assertEquals(Set.of("ACARA", "RUNDOWN_ITEM", "SEKSI", "USERS"), tableNames());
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

    private Set<String> tableNames() throws SQLException {
        Set<String> names = new TreeSet<>();
        try (Connection connection = dataSource.getConnection();
             ResultSet tables = connection.getMetaData().getTables(null, "PUBLIC", "%", new String[]{"TABLE"})) {
            while (tables.next()) {
                names.add(tables.getString("TABLE_NAME"));
            }
        }
        return names;
    }
}
