package org.delcom.ifs25033springbootkepanitiaan.usecase;

import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.UserRepository;
import org.delcom.ifs25033springbootkepanitiaan.adapter.security.BCryptPasswordHasher;
import org.delcom.ifs25033springbootkepanitiaan.domain.PasswordHasher;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Role;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.User;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserUseCaseTests {
    private final PasswordHasher passwordHasher = new BCryptPasswordHasher();

    @Test
    void listsUsersAndReportsMissingUser() throws Exception {
        UserRepository repository = new UserRepository();
        User first = repository.saveNew("first", "hash-1", "Nama Satu", Role.USER);
        User second = repository.saveNew("second", "hash-2", "Nama Dua", Role.ADMIN);
        UserUseCase useCase = new UserUseCase(repository, passwordHasher);

        assertEquals(List.of(first, second), useCase.listUsers());
        assertEquals(first, useCase.getUser(first.getId()));

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class, () -> useCase.getUser(999)
        );
        assertEquals("Pengguna dengan ID 999 tidak ditemukan.", exception.getMessage());
    }

    @Test
    void updatesProfileAndHandlesOptionalPassword() throws Exception {
        UserRepository repository = new UserRepository();
        User original = repository.saveNew("user", passwordHasher.hash("oldpass8"), "Nama Lama", Role.USER);
        UserUseCase useCase = new UserUseCase(repository, passwordHasher);
        String oldHash = original.getPasswordHash();

        assertThrows(ValidationException.class, () -> useCase.updateProfile(original.getId(), null, null));
        assertThrows(ValidationException.class, () -> useCase.updateProfile(original.getId(), "  ", null));
        assertThrows(
                ValidationException.class,
                () -> useCase.updateProfile(original.getId(), "Nama", "short7")
        );

        User unchangedPassword = useCase.updateProfile(original.getId(), "  Nama Baru  ", null);
        assertEquals("Nama Baru", unchangedPassword.getFullName());
        assertEquals(oldHash, unchangedPassword.getPasswordHash());

        useCase.updateProfile(original.getId(), "Nama Dua", "");
        useCase.updateProfile(original.getId(), "Nama Tiga", "   ");
        assertEquals(oldHash, original.getPasswordHash());

        User changedPassword = useCase.updateProfile(original.getId(), "Nama Empat", "newpass8");
        assertNotEquals(oldHash, changedPassword.getPasswordHash());
        assertTrue(passwordHasher.matches("newpass8", changedPassword.getPasswordHash()));
    }

    @Test
    void updatesPhotoAndRejectsEmptyOrMissingTarget() throws Exception {
        UserRepository repository = new UserRepository();
        User user = repository.saveNew("user", "hash", "Nama", Role.USER);
        UserUseCase useCase = new UserUseCase(repository, passwordHasher);

        assertThrows(ValidationException.class, () -> useCase.updatePhoto(user.getId(), null));
        assertThrows(ValidationException.class, () -> useCase.updatePhoto(user.getId(), "  "));
        assertThrows(EntityNotFoundException.class, () -> useCase.updatePhoto(999, "uploads/photo.png"));

        User updated = useCase.updatePhoto(user.getId(), "uploads/photo.png");
        assertEquals("uploads/photo.png", updated.getPhotoPath());
    }
}
