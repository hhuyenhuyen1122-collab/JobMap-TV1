package com.jobmap.server.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Lưu file CV trên đĩa (thư mục jobmap.upload-dir/cv). */
@Component
public class FileStore {
    private final Path dir;

    public FileStore(@Value("${jobmap.upload-dir:uploads}") String uploadDir) throws IOException {
        this.dir = Paths.get(uploadDir, "cv").toAbsolutePath().normalize();
        Files.createDirectories(dir);
    }

    /** Ghi file, trả về tên file đã lưu. */
    public String store(long applicantId, String originalName, byte[] data) throws IOException {
        String safe = (originalName == null || originalName.isBlank() ? "cv.pdf" : originalName)
                .replaceAll("[^a-zA-Z0-9._-]", "_");
        String stored = applicantId + "-" + System.currentTimeMillis() + "-" + safe;
        Files.write(dir.resolve(stored), data);
        return stored;
    }

    public Path resolve(String storedName) {
        Path p = dir.resolve(storedName).normalize();
        if (!p.startsWith(dir)) throw new IllegalArgumentException("Đường dẫn không hợp lệ");
        return p;
    }
}
