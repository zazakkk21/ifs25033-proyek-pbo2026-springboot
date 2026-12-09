package org.delcom.ifs25033springbootkepanitiaan.adapter.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileStorageTests {
    @Test
    void storesImagesWithSafeGeneratedNamesAndDeletesOnlyFilesInsideRoot(@TempDir Path tempDir) throws Exception {
        FileStorage storage = new FileStorage(tempDir.toString());
        assertEquals(tempDir.toAbsolutePath().normalize(), storage.root());
        String path = storage.store(
                "covers/acara",
                "poster.PNG",
                new ByteArrayInputStream("gambar".getBytes(StandardCharsets.UTF_8))
        );

        assertTrue(path.matches("covers/acara/[0-9a-f-]+\\.png"));
        assertTrue(Files.exists(storage.resolve(path)));
        assertTrue(storage.delete(path));
        assertFalse(storage.delete(path));
        assertThrows(IllegalArgumentException.class, () -> storage.delete("../di-luar.png"));
    }

    @Test
    void resolvesPathsAndRejectsEmptyOrEscapingValues(@TempDir Path tempDir) {
        FileStorage storage = new FileStorage(tempDir.toString());
        assertEquals(tempDir.resolve("covers/acara").normalize(), storage.resolve("covers/acara"));
        assertThrows(IllegalArgumentException.class, () -> storage.resolve(null));
        assertThrows(IllegalArgumentException.class, () -> storage.resolve("  "));
        assertThrows(IllegalArgumentException.class, () -> storage.resolve("../di-luar"));
        assertThrows(IllegalArgumentException.class, () -> storage.resolve("."));
    }

    @Test
    void fallsBackToBinForMissingOrUnreasonableExtensions(@TempDir Path tempDir) throws Exception {
        FileStorage storage = new FileStorage(tempDir.toString());
        String nullName = storage.store(
                "test-files", null, new ByteArrayInputStream(new byte[]{1})
        );
        String extensionless = storage.store(
                "test-files", "poster", new ByteArrayInputStream(new byte[]{1})
        );
        String longExtension = storage.store(
                "test-files", "poster.abcdefghijkl", new ByteArrayInputStream(new byte[]{1})
        );

        assertTrue(nullName.endsWith(".bin"));
        assertTrue(extensionless.endsWith(".bin"));
        assertTrue(longExtension.endsWith(".bin"));
    }
}
