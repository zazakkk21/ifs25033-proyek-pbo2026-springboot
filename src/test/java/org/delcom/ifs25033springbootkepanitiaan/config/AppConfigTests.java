package org.delcom.ifs25033springbootkepanitiaan.config;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.delcom.ifs25033springbootkepanitiaan.adapter.repository.UserRepository;
import org.delcom.ifs25033springbootkepanitiaan.adapter.security.BCryptPasswordHasher;
import org.delcom.ifs25033springbootkepanitiaan.adapter.security.HmacSessionTokenService;
import org.delcom.ifs25033springbootkepanitiaan.adapter.storage.FileStorage;
import org.delcom.ifs25033springbootkepanitiaan.domain.SessionTokenService;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.ValidationException;
import org.delcom.ifs25033springbootkepanitiaan.usecase.AuthUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;

import java.nio.file.Path;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AppConfigTests {
    private static final String WARNING =
            "SESSION_SECRET belum diatur atau terlalu pendek; cookie login tidak berlaku setelah restart";

    @AfterEach
    void clearConfiguredSessionService() {
        org.delcom.ifs25033springbootkepanitiaan.framework.auth.AuthSession.configure(null);
    }

    @Test
    void keepsOrdinaryDatabaseUrl() {
        assertEquals(
                "jdbc:postgresql://localhost:5432/proyek_pbo2026_kepanitiaan",
                AppConfig.sanitizeDatabaseUrl("jdbc:postgresql://localhost:5432/proyek_pbo2026_kepanitiaan")
        );
    }

    @Test
    void removesUrlQueryString() {
        assertEquals(
                "jdbc:postgresql://localhost:5432/proyek_pbo2026_kepanitiaan",
                AppConfig.sanitizeDatabaseUrl(
                        "jdbc:postgresql://localhost:5432/proyek_pbo2026_kepanitiaan?ssl=true&password=hidden"
                )
        );
    }

    @Test
    void removesCredentialsFromUrlAuthority() {
        assertEquals(
                "jdbc:postgresql://localhost:5432/proyek_pbo2026_kepanitiaan",
                AppConfig.sanitizeDatabaseUrl(
                        "jdbc:postgresql://user:secret@localhost:5432/proyek_pbo2026_kepanitiaan"
                )
        );
    }

    @Test
    void supportsH2UrlWithoutUriAuthority() {
        assertEquals(
                "jdbc:h2:mem:proyek_pbo2026_kepanitiaan;MODE=PostgreSQL",
                AppConfig.sanitizeDatabaseUrl("jdbc:h2:mem:proyek_pbo2026_kepanitiaan;MODE=PostgreSQL")
        );
    }

    @Test
    void supportsDatabaseUrlWithoutPath() {
        assertEquals(
                "jdbc:postgresql://localhost:5432",
                AppConfig.sanitizeDatabaseUrl("jdbc:postgresql://localhost:5432")
        );
    }

    @Test
    void keepsAtSignAfterDatabaseAuthority() {
        assertEquals(
                "jdbc:postgresql://localhost:5432/db@label",
                AppConfig.sanitizeDatabaseUrl("jdbc:postgresql://localhost:5432/db@label")
        );
    }

    @Test
    void registersUploadLocationWithOrWithoutTrailingSlash(@TempDir Path tempDir) {
        ResourceHandlerRegistry registry = mock(ResourceHandlerRegistry.class);
        ResourceHandlerRegistration registration = mock(ResourceHandlerRegistration.class);
        when(registry.addResourceHandler("/uploads/**")).thenReturn(registration);
        AppConfig config = new AppConfig();

        config.uploadResourceConfigurer(new FileStorage(tempDir.toString())).addResourceHandlers(registry);
        Path nonexistentDirectory = tempDir.resolve("not-created");
        config.uploadResourceConfigurer(new FileStorage(nonexistentDirectory.toString()))
                .addResourceHandlers(registry);

        verify(registration).addResourceLocations(tempDir.toUri().toString());
        verify(registration).addResourceLocations(nonexistentDirectory.toUri().toString() + "/");
    }

    @Test
    void acceptsOnlyConfiguredSessionSecretsThatAreLongAndNotPlaceholders() {
        assertTrue(AppConfig.isConfiguredSessionSecret("a-session-secret-with-at-least-32-chars"));
        assertFalse(AppConfig.isConfiguredSessionSecret(null));
        assertFalse(AppConfig.isConfiguredSessionSecret(""));
        assertFalse(AppConfig.isConfiguredSessionSecret("                                "));
        assertFalse(AppConfig.isConfiguredSessionSecret("too-short"));
        assertFalse(AppConfig.isConfiguredSessionSecret(AppConfig.SESSION_SECRET_PLACEHOLDER));
    }

    @Test
    void usesConfiguredSessionSecretWhenValid() {
        String secret = "valid-session-secret-with-at-least-32-chars";
        SessionTokenService service = new AppConfig().sessionTokenService(secret);
        Instant now = Instant.parse("2026-12-09T00:00:00Z");
        String token = service.issue(7, now.plusSeconds(60));

        assertInstanceOf(HmacSessionTokenService.class, service);
        assertEquals(7, service.verify(token, now).orElseThrow());
        assertFalse(service.verify(token, now.plusSeconds(60)).isPresent());
    }

    @Test
    void generatesRandomSessionSecretAndLogsWarningForMissingShortAndPlaceholderValues() {
        Logger logger = (Logger) LoggerFactory.getLogger(AppConfig.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            AppConfig config = new AppConfig();
            SessionTokenService missingSecretService = config.sessionTokenService("");
            SessionTokenService shortSecretService = config.sessionTokenService("short-secret");
            SessionTokenService placeholderService =
                    config.sessionTokenService(AppConfig.SESSION_SECRET_PLACEHOLDER);

            Instant now = Instant.parse("2026-12-09T00:00:00Z");
            String token = missingSecretService.issue(7, now.plusSeconds(60));
            HmacSessionTokenService suppliedEmptySecret = new HmacSessionTokenService(new byte[32]);

            assertEquals(7, missingSecretService.verify(token, now).orElseThrow());
            assertTrue(suppliedEmptySecret.verify(token, now).isEmpty());
            assertEquals(7, shortSecretService.verify(
                    shortSecretService.issue(7, now.plusSeconds(60)), now
            ).orElseThrow());
            assertEquals(7, placeholderService.verify(
                    placeholderService.issue(7, now.plusSeconds(60)), now
            ).orElseThrow());
            assertEquals(3L, appender.list.stream()
                    .filter(event -> event.getLevel() == Level.WARN && WARNING.equals(event.getFormattedMessage()))
                    .count());
            assertTrue(appender.list.stream().noneMatch(event ->
                    event.getFormattedMessage().contains("short-secret")
                            || event.getFormattedMessage().contains(AppConfig.SESSION_SECRET_PLACEHOLDER)));
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }

    @Test
    void rootAdminApplicationRunnerFailsWithValidationMessageForShortPassword() {
        AuthUseCase authUseCase = new AuthUseCase(new UserRepository(), new BCryptPasswordHasher());
        ApplicationRunner runner = new AppConfig().seedRootAdmin(authUseCase, "admin", "1234567");
        ApplicationArguments arguments = new DefaultApplicationArguments(new String[0]);

        ValidationException exception = assertThrows(
                ValidationException.class, () -> runner.run(arguments)
        );
        assertEquals("ROOT_PASSWORD wajib diisi di .env (minimal 8 karakter)", exception.getMessage());
    }
}
