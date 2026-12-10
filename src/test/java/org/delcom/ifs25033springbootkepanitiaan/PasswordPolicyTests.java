package org.delcom.ifs25033springbootkepanitiaan;

import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.UserRepository;
import org.delcom.ifs25033springbootkepanitiaan.adapter.security.BCryptPasswordHasher;
import org.delcom.ifs25033springbootkepanitiaan.domain.PasswordHasher;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Role;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.ValidationException;
import org.delcom.ifs25033springbootkepanitiaan.usecase.AuthUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.UserUseCase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordPolicyTests {
    private final PasswordHasher passwordHasher = new BCryptPasswordHasher();

    @Test
    void bcryptUsesDifferentSaltAndMatchesOriginalPassword() {
        String firstHash = passwordHasher.hash("password8");
        String secondHash = passwordHasher.hash("password8");

        assertNotEquals(firstHash, secondHash);
        assertTrue(passwordHasher.matches("password8", firstHash));
        assertFalse(passwordHasher.matches("wrongpass", firstHash));
    }

    @Test
    void registrationRequiresAtLeastEightCharactersAndStoresBcryptHash() throws ValidationException {
        UserRepository repository = new UserRepository();
        AuthUseCase authUseCase = new AuthUseCase(repository, passwordHasher);

        assertThrows(ValidationException.class, () -> authUseCase.register("student", "short7", "Student"));

        var user = authUseCase.register("student", "password8", "Student");
        assertTrue(passwordHasher.matches("password8", user.getPasswordHash()));
    }

    @Test
    void rootPasswordIsHashedWithoutEightCharacterMinimum() throws ValidationException {
        UserRepository repository = new UserRepository();
        AuthUseCase authUseCase = new AuthUseCase(repository, passwordHasher);

        var admin = authUseCase.ensureRootAdmin("admin", "rootpass8");

        assertTrue(admin.getRole() == Role.ADMIN);
        assertTrue(passwordHasher.matches("rootpass8", admin.getPasswordHash()));
    }

    @Test
    void profilePasswordChangeRequiresEightCharactersAndStoresBcryptHash() throws Exception {
        UserRepository repository = new UserRepository();
        AuthUseCase authUseCase = new AuthUseCase(repository, passwordHasher);
        var user = authUseCase.register("student", "password8", "Student");
        UserUseCase userUseCase = new UserUseCase(repository, passwordHasher);

        assertThrows(
                ValidationException.class,
                () -> userUseCase.updateProfile(user.getId(), "Student", "short7")
        );

        var updatedUser = userUseCase.updateProfile(user.getId(), "Student", "newpass8");
        assertTrue(passwordHasher.matches("newpass8", updatedUser.getPasswordHash()));
    }
}
