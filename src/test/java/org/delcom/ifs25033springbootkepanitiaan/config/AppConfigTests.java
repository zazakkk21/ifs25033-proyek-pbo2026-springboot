package org.delcom.ifs25033springbootkepanitiaan.config;

import org.delcom.ifs25033springbootkepanitiaan.adapter.storage.FileStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AppConfigTests {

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
}
