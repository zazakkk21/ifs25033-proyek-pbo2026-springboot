package org.delcom.ifs25033springbootkepanitiaan.adapter.repository;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Role;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.User;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcUserRepositoryTests extends JdbcRepositoryTestSupport {

    @Test
    void savesReadsUpdatesFindsAndDeletesUsers() {
        JdbcUserRepository repository = new JdbcUserRepository(dataSource);
        User saved = repository.saveNew("campus-user", "hash-1", "Nama Pengguna", Role.USER);

        assertTrue(saved.getId() > 0);
        assertNull(saved.getPhotoPath());
        assertEquals(Optional.of(saved.getId()), repository.findById(saved.getId()).map(User::getId));
        assertTrue(repository.findById(999).isEmpty());
        assertEquals(saved.getId(), repository.findByUsername("CAMPUS-USER").orElseThrow().getId());
        assertTrue(repository.findByUsername("missing-user").isEmpty());

        User admin = repository.save(new User(
                0, "campus-admin", "hash-2", "Nama Admin", Role.ADMIN, "ignored-on-insert.png"
        ));
        assertEquals(Role.ADMIN, admin.getRole());
        assertNull(admin.getPhotoPath());

        admin.changeFullName("Nama Admin Baru");
        repository.update(admin);
        assertEquals("Nama Admin Baru", repository.findById(admin.getId()).orElseThrow().getFullName());
        assertNull(repository.findById(admin.getId()).orElseThrow().getPhotoPath());

        admin.changePhotoPath("uploads/admin.png");
        repository.update(admin);
        assertEquals("uploads/admin.png", repository.findById(admin.getId()).orElseThrow().getPhotoPath());

        assertEquals(List.of(userId, saved.getId(), admin.getId()),
                repository.findAll().stream().map(User::getId).toList());
        assertEquals(List.of(admin.getId()),
                repository.findBy(user -> user.getRole() == Role.ADMIN).stream().map(User::getId).toList());
        assertTrue(repository.findBy(user -> user.getUsername().equals("not-present")).isEmpty());

        assertTrue(repository.deleteById(saved.getId()));
        assertFalse(repository.deleteById(saved.getId()));
        assertTrue(repository.findById(saved.getId()).isEmpty());
    }

    @Test
    void rejectsDuplicateUsernamesWithWrappedSqlException() {
        JdbcUserRepository repository = new JdbcUserRepository(dataSource);
        repository.saveNew("duplicate-user", "hash-1", "Nama Satu", Role.USER);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> repository.saveNew("duplicate-user", "hash-2", "Nama Dua", Role.USER)
        );

        assertEquals("Gagal menyimpan pengguna", exception.getMessage());
        assertInstanceOf(SQLException.class, exception.getCause());
    }

    @Test
    void reportsWhenGeneratedUserIdIsUnavailable() throws Exception {
        JdbcUserRepository repository = new JdbcUserRepository(dataSourceWithoutGeneratedKeys());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> repository.saveNew("new-user", "hash", "Nama", Role.USER)
        );

        assertEquals("Gagal mendapatkan ID pengguna baru", exception.getMessage());
    }

    @Test
    void wrapsSqlExceptionsFromEachRepositoryOperation() throws Exception {
        JdbcUserRepository repository = new JdbcUserRepository(failingDataSource());

        assertFailure("Gagal membaca daftar pengguna", repository::findAll);
        assertFailure("Gagal membaca pengguna", () -> repository.findById(1));
        assertFailure("Gagal mencari pengguna", () -> repository.findByUsername("user"));
        assertFailure(
                "Gagal menyimpan pengguna",
                () -> repository.saveNew("user", "hash", "Nama", Role.USER)
        );
        assertFailure("Gagal menghapus pengguna", () -> repository.deleteById(1));
        assertFailure(
                "Gagal mengubah pengguna",
                () -> repository.update(new User(1, "user", "hash", "Nama", Role.USER, null))
        );
    }

    @Test
    void ignoresOptionalQueryCloseFailuresButWrapsQueryReadFailure() throws Exception {
        assertTrue(new JdbcUserRepository(dataSourceWithResultSetFailures(
                null, new SQLException("result set close failed")
        )).findById(1).isEmpty());
        assertTrue(new JdbcUserRepository(dataSourceWithStatementCloseFailure()).findById(1).isEmpty());
        assertTrue(new JdbcUserRepository(dataSourceWithConnectionCloseFailure()).findById(1).isEmpty());

        SQLException readFailure = new SQLException("result set read failed");
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> new JdbcUserRepository(dataSourceWithResultSetFailures(readFailure, null)).findById(1)
        );
        assertEquals("Gagal membaca pengguna", exception.getMessage());
        assertEquals(readFailure, exception.getCause());
    }

    private static void assertFailure(String message, Runnable operation) {
        IllegalStateException exception = assertThrows(IllegalStateException.class, operation::run);
        assertEquals(message, exception.getMessage());
        assertInstanceOf(SQLException.class, exception.getCause());
    }
}
