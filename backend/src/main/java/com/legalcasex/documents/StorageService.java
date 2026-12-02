package com.legalcasex.documents;

import com.legalcasex.common.ApiException;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class StorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "pdf", "png", "jpg", "jpeg", "txt", "doc", "docx", "xls", "xlsx", "csv");

    private final Path root;
    private final long maxSizeBytes;

    public StorageService(@Value("${legalcasex.storage.location}") String location,
                          @Value("${legalcasex.storage.max-size-bytes}") long maxSizeBytes) {
        this.root = Paths.get(location).toAbsolutePath().normalize();
        this.maxSizeBytes = maxSizeBytes;
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(root);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize storage directory", ex);
        }
    }

    public StoredFile store(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("A non-empty file is required");
        }
        if (file.getSize() > maxSizeBytes) {
            throw ApiException.badRequest("File exceeds the maximum allowed size of " + maxSizeBytes + " bytes");
        }
        String originalName = sanitizeOriginalName(file.getOriginalFilename());
        String extension = extensionOf(originalName);
        if (extension == null || !ALLOWED_EXTENSIONS.contains(extension)) {
            throw ApiException.badRequest("Unsupported file type. Allowed: " + ALLOWED_EXTENSIONS);
        }
        String contentType = file.getContentType() == null || file.getContentType().isBlank()
                ? "application/octet-stream" : file.getContentType();
        LocalDate today = LocalDate.now();
        String relativeFolder = folder + "/" + today.getYear() + "/" + String.format("%02d", today.getMonthValue());
        String storedName = UUID.randomUUID() + "." + extension;
        Path directory = root.resolve(relativeFolder).normalize();
        ensureInsideRoot(directory);
        try {
            Files.createDirectories(directory);
            Path target = directory.resolve(storedName).normalize();
            ensureInsideRoot(target);
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
            }
            String relativePath = relativeFolder + "/" + storedName;
            return new StoredFile(storedName, originalName, contentType, file.getSize(), relativePath,
                    checksum(target));
        } catch (IOException ex) {
            throw ApiException.badRequest("Unable to store file: " + ex.getMessage());
        }
    }

    public StoredFile storeBytes(byte[] data, String originalName, String contentType, String folder) {
        if (data == null || data.length == 0) {
            throw ApiException.badRequest("Synthetic file data is required");
        }
        if (data.length > maxSizeBytes) {
            throw ApiException.badRequest("File exceeds the maximum allowed size");
        }
        String cleaned = sanitizeOriginalName(originalName);
        String extension = extensionOf(cleaned);
        if (extension == null || !ALLOWED_EXTENSIONS.contains(extension)) {
            throw ApiException.badRequest("Unsupported synthetic file type");
        }
        LocalDate today = LocalDate.now();
        String relativeFolder = folder + "/" + today.getYear() + "/" + String.format("%02d", today.getMonthValue());
        String storedName = UUID.randomUUID() + "." + extension;
        Path directory = root.resolve(relativeFolder).normalize();
        ensureInsideRoot(directory);
        try {
            Files.createDirectories(directory);
            Path target = directory.resolve(storedName).normalize();
            ensureInsideRoot(target);
            Files.write(target, data);
            return new StoredFile(storedName, cleaned,
                    contentType == null || contentType.isBlank() ? "application/octet-stream" : contentType,
                    data.length, relativeFolder + "/" + storedName, checksum(target));
        } catch (IOException ex) {
            throw ApiException.badRequest("Unable to store synthetic file: " + ex.getMessage());
        }
    }

    public Resource load(String relativePath) {
        Path target = root.resolve(relativePath).normalize();
        ensureInsideRoot(target);
        if (!Files.exists(target) || !Files.isRegularFile(target)) {
            throw ApiException.notFound("Stored file not found");
        }
        return new FileSystemResource(target);
    }

    public String checksum(Path path) {
        try (InputStream input = Files.newInputStream(path)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (Exception ex) {
            throw ApiException.badRequest("Unable to checksum file");
        }
    }

    public String sanitizeOriginalName(String name) {
        if (name == null || name.isBlank()) {
            return "document";
        }
        String cleaned = Paths.get(name.replace('\\', '/')).getFileName().toString();
        cleaned = cleaned.replaceAll("[\\p{Cntrl}]", "").trim();
        if (cleaned.isBlank()) {
            return "document";
        }
        return cleaned.length() > 255 ? cleaned.substring(cleaned.length() - 255) : cleaned;
    }

    private String extensionOf(String name) {
        int index = name.lastIndexOf('.');
        if (index < 0 || index == name.length() - 1) {
            return null;
        }
        return name.substring(index + 1).toLowerCase(Locale.ROOT);
    }

    private void ensureInsideRoot(Path path) {
        if (!path.toAbsolutePath().normalize().startsWith(root)) {
            throw ApiException.badRequest("Invalid storage path");
        }
    }

    public record StoredFile(String fileName, String originalName, String contentType, long sizeBytes,
                             String relativePath, String checksum) {
    }
}
