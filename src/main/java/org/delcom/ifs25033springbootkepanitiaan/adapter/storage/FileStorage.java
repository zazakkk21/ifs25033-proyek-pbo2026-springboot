package org.delcom.ifs25033springbootkepanitiaan.adapter.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

/**
 * Menyimpan dan menghapus file upload di dalam folder lokal aplikasi.
 */
public class FileStorage {
    private final Path root;

    public FileStorage(String uploadDir) {
        this.root = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    public Path root() {
        return root;
    }

    public String store(String folder, String originalFilename, InputStream content) throws IOException {
        Path directory = resolve(folder);
        Files.createDirectories(directory);

        String extension = extensionOf(originalFilename);
        String filename = UUID.randomUUID() + extension;
        Path target = directory.resolve(filename);
        Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
        return folder + "/" + filename;
    }

    public Path resolve(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new IllegalArgumentException("Path file tidak boleh kosong");
        }
        Path resolved = root.resolve(relativePath).normalize();
        if (!resolved.startsWith(root) || resolved.equals(root)) {
            throw new IllegalArgumentException("Path file harus berada di dalam direktori penyimpanan");
        }
        return resolved;
    }

    public boolean delete(String relativePath) throws IOException {
        return Files.deleteIfExists(resolve(relativePath));
    }

    private static String extensionOf(String originalFilename) {
        if (originalFilename == null || !originalFilename.contains(".")) {
            return ".bin";
        }
        String ext = originalFilename.substring(originalFilename.lastIndexOf('.')).toLowerCase(Locale.ROOT);
        if (ext.length() > 10) {
            return ".bin";
        }
        return ext;
    }
}