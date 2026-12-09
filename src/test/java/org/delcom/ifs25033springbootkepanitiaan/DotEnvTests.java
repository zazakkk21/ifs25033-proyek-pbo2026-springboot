package org.delcom.ifs25033springbootkepanitiaan;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mockStatic;

class DotEnvTests {
    private final List<String> propertiesToClear = new ArrayList<>();

    @AfterEach
    void clearTestProperties() {
        propertiesToClear.forEach(System::clearProperty);
    }

    @Test
    void loadsSupportedLinesAndPreservesExistingEnvironmentAndProperties(@TempDir Path tempDir) throws IOException {
        String suffix = UUID.randomUUID().toString();
        String spacedKey = propertyKey("spaced-" + suffix);
        String singleQuotedKey = propertyKey("single-" + suffix);
        String doubleQuotedKey = propertyKey("double-" + suffix);
        String equalsKey = propertyKey("equals-" + suffix);
        String unmatchedKey = propertyKey("unmatched-" + suffix);
        String unmatchedSingleKey = propertyKey("unmatched-single-" + suffix);
        String emptyKey = propertyKey("empty-" + suffix);
        String missingEqualsKey = propertyKey("missing-equals-" + suffix);
        String propertyKey = propertyKey("existing-" + suffix);
        String environmentKey = System.getenv().keySet().iterator().next();
        System.setProperty(propertyKey, "keep-this-property");
        propertiesToClear.add(propertyKey);
        String previousEnvironmentKeyProperty = System.getProperty(environmentKey);

        Path envFile = tempDir.resolve("example.env");
        Files.writeString(envFile, String.join(System.lineSeparator(),
                "",
                "   ",
                "# comment",
                "line without equals",
                "=value without a key",
                "  " + spacedKey + "  =  value with spaces  ",
                singleQuotedKey + "='single value'",
                doubleQuotedKey + "=\"double value\"",
                equalsKey + "=left=right",
                unmatchedKey + "=\"not matched'",
                unmatchedSingleKey + "='not matched\"",
                emptyKey + "=",
                environmentKey + "=must-not-replace-environment",
                propertyKey + "=must-not-replace-property"
        ));

        DotEnv.load(envFile);

        assertEquals("value with spaces", System.getProperty(spacedKey));
        assertEquals("single value", System.getProperty(singleQuotedKey));
        assertEquals("double value", System.getProperty(doubleQuotedKey));
        assertEquals("left=right", System.getProperty(equalsKey));
        assertEquals("\"not matched'", System.getProperty(unmatchedKey));
        assertEquals("'not matched\"", System.getProperty(unmatchedSingleKey));
        assertEquals("", System.getProperty(emptyKey));
        assertEquals("keep-this-property", System.getProperty(propertyKey));
        assertEquals(previousEnvironmentKeyProperty, System.getProperty(environmentKey));
        assertNull(System.getProperty(missingEqualsKey));

        propertiesToClear.addAll(List.of(
                spacedKey, singleQuotedKey, doubleQuotedKey, equalsKey,
                unmatchedKey, unmatchedSingleKey, emptyKey
        ));
    }

    @Test
    void noArgumentLoadUsesTheConventionalPathWithoutOpeningARealFile() throws IOException {
        Path conventionalPath = Path.of(".env");
        try (MockedStatic<Files> files = mockStatic(Files.class)) {
            files.when(() -> Files.isRegularFile(conventionalPath)).thenReturn(false);

            assertDoesNotThrow(() -> DotEnv.load());

            files.verify(() -> Files.isRegularFile(conventionalPath));
        }
    }

    @Test
    void missingFileIsIgnored(@TempDir Path tempDir) {
        assertDoesNotThrow(() -> DotEnv.load(tempDir.resolve("missing.env")));
    }

    @Test
    void readFailureIsPropagatedAsIOException(@TempDir Path tempDir) {
        Path unreadableFile = tempDir.resolve("unreadable.env");
        try (MockedStatic<Files> files = mockStatic(Files.class)) {
            files.when(() -> Files.isRegularFile(unreadableFile)).thenReturn(true);
            files.when(() -> Files.readAllLines(unreadableFile)).thenThrow(new IOException("read failed"));

            assertThrows(IOException.class, () -> DotEnv.load(unreadableFile));
        }
    }

    private String propertyKey(String suffix) {
        String key = "test.dotenv." + suffix;
        propertiesToClear.add(key);
        return key;
    }
}
