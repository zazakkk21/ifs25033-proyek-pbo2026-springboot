package org.delcom.ifs25033springbootkepanitiaan.usecase;

import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.UserRepository;
import org.delcom.ifs25033springbootkepanitiaan.adapter.security.BCryptPasswordHasher;
import org.delcom.ifs25033springbootkepanitiaan.domain.PasswordHasher;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Role;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.User;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthUseCaseTests {
    private final PasswordHasher passwordHasher = new BCryptPasswordHasher();

    @Test
    void registerValidatesFieldsDuplicateUsernameAndStoresBcryptHash() throws Exception {
        UserRepository repository = new UserRepository();
        AuthUseCase useCase = new AuthUseCase(repository, passwordHasher);

        assertValidation("Username tidak boleh kosong", () -> useCase.register(null, "password8", "Nama"));
        assertValidation("Username tidak boleh kosong", () -> useCase.register("  ", "password8", "Nama"));
        assertValidation("Password minimal 8 karakter", () -> useCase.register("user", null, "Nama"));
        assertValidation("Password minimal 8 karakter", () -> useCase.register("user", "short7", "Nama"));
        assertValidation("Nama lengkap tidak boleh kosong", () -> useCase.register("user", "password8", null));
        assertValidation("Nama lengkap tidak boleh kosong", () -> useCase.register("user", "password8", "  "));

        User created = useCase.register("  student  ", "password8", "  Nama Uji  ");
        assertEquals("student", created.getUsername());
        assertEquals("Nama Uji", created.getFullName());
        assertEquals(Role.USER, created.getRole());
        assertNotEquals("password8", created.getPasswordHash());
        assertTrue(passwordHasher.matches("password8", created.getPasswordHash()));
        assertValidation(
                "Username sudah dipakai",
                () -> useCase.register("student", "password8", "Nama Lain")
        );
    }

    @Test
    void loginValidatesFieldsAndUsesSameMessageForUnknownUserAndWrongPassword() throws Exception {
        UserRepository repository = new UserRepository();
        AuthUseCase useCase = new AuthUseCase(repository, passwordHasher);
        User registered = useCase.register("student", "password8", "Nama");

        assertValidation("Username tidak boleh kosong", () -> useCase.login(null, "password8"));
        assertValidation("Username tidak boleh kosong", () -> useCase.login("  ", "password8"));
        assertValidation("Password tidak boleh kosong", () -> useCase.login("student", null));
        assertValidation("Password tidak boleh kosong", () -> useCase.login("student", ""));

        String unknownUserMessage = validationMessage(() -> useCase.login("unknown", "password8"));
        String wrongPasswordMessage = validationMessage(() -> useCase.login("student", "wrongpass"));
        assertEquals("Username atau password salah", unknownUserMessage);
        assertEquals(unknownUserMessage, wrongPasswordMessage);
        assertSame(registered, useCase.login(" student ", "password8"));
    }

    @Test
    void ensureRootAdminValidatesCredentialsReusesExistingUserAndHashesShortRootPassword() throws Exception {
        UserRepository repository = new UserRepository();
        AuthUseCase useCase = new AuthUseCase(repository, passwordHasher);

        assertValidation("ROOT_USERNAME tidak boleh kosong", () -> useCase.ensureRootAdmin(null, "root"));
        assertValidation("ROOT_USERNAME tidak boleh kosong", () -> useCase.ensureRootAdmin("  ", "root"));
        assertValidation("ROOT_PASSWORD tidak boleh kosong", () -> useCase.ensureRootAdmin("admin", null));
        assertValidation("ROOT_PASSWORD tidak boleh kosong", () -> useCase.ensureRootAdmin("admin", ""));

        User existing = repository.saveNew("admin", "existing-hash", "Nama Admin", Role.ADMIN);
        assertSame(existing, useCase.ensureRootAdmin(" admin ", "new-secret"));

        User root = useCase.ensureRootAdmin("root", "short");
        assertEquals(Role.ADMIN, root.getRole());
        assertEquals("Administrator", root.getFullName());
        assertNotEquals("short", root.getPasswordHash());
        assertTrue(passwordHasher.matches("short", root.getPasswordHash()));
    }

    private static void assertValidation(String message, CheckedAction action) {
        assertEquals(message, validationMessage(action));
    }

    private static String validationMessage(CheckedAction action) {
        ValidationException exception = assertThrows(ValidationException.class, action::run);
        return exception.getMessage();
    }

    @FunctionalInterface
    private interface CheckedAction {
        void run() throws Exception;
    }
}
