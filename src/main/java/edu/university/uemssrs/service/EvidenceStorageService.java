package edu.university.uemssrs.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Handles secure private filesystem storage, content validation, path traversal prevention,
 * and SHA-256 integrity checksum verification for safeguarding evidence attachments.
 */
@Service
public class EvidenceStorageService {

    public static final long MAX_FILE_SIZE = 10L * 1024L * 1024L;

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "image/png",
            "image/jpeg",
            "image/webp",
            "text/plain",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "audio/mpeg",
            "video/mp4"
    );

    private static final Map<String, Set<String>> ALLOWED_EXTENSIONS_BY_MIME = Map.of(
            "application/pdf", Set.of("pdf"),
            "image/png", Set.of("png"),
            "image/jpeg", Set.of("jpg", "jpeg"),
            "image/webp", Set.of("webp"),
            "text/plain", Set.of("txt"),
            "application/msword", Set.of("doc"),
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document", Set.of("docx"),
            "audio/mpeg", Set.of("mp3"),
            "video/mp4", Set.of("mp4")
    );

    private final Path storageRoot;

    public EvidenceStorageService(
            @Value("${uemssrs.evidence.storage-dir:./data/evidence}") String storageDir) {
        this.storageRoot = Path.of(storageDir).toAbsolutePath().normalize();
    }

    /**
     * Validates and stores an uploaded evidence file, returning the sanitized file metadata,
     * generated storage key, and SHA-256 checksum.
     */
    public StoredEvidenceFile store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Evidence file is required and cannot be empty.");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("Evidence file size cannot exceed 10 MB.");
        }

        String sanitizedFileName = sanitizeFileName(file.getOriginalFilename());
        String contentType = normalizeContentType(file.getContentType());
        String extension = extractExtension(sanitizedFileName);

        validateContentTypeAndExtension(contentType, extension);

        String storageKey = "EVD-" + UUID.randomUUID() + "." + extension;
        Path targetPath = resolveSafePath(storageKey);

        try {
            Files.createDirectories(storageRoot);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            try (InputStream inputStream = file.getInputStream();
                 DigestInputStream digestStream = new DigestInputStream(inputStream, digest)) {
                Files.copy(digestStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }

            String checksum = HexFormat.of().formatHex(digest.digest());

            return new StoredEvidenceFile(
                    sanitizedFileName,
                    contentType,
                    file.getSize(),
                    storageKey,
                    checksum
            );
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable.", e);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to securely store evidence file.", e);
        }
    }

    /**
     * Loads a stored evidence file as a Spring Resource and verifies its SHA-256 integrity checksum.
     */
    public Resource loadAsResource(String storageKey, String expectedChecksum) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new IllegalArgumentException("Storage key is required.");
        }

        Path filePath = resolveSafePath(storageKey.trim());
        if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            throw new IllegalStateException("Stored evidence file could not be found.");
        }

        if (expectedChecksum != null && !expectedChecksum.isBlank()) {
            String actualChecksum = computeChecksum(filePath);
            if (!expectedChecksum.equalsIgnoreCase(actualChecksum)) {
                throw new IllegalStateException("Evidence integrity verification failed.");
            }
        }

        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new IllegalStateException("Evidence file is not readable.");
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new IllegalStateException("Invalid evidence storage path.", e);
        }
    }

    private Path resolveSafePath(String storageKey) {
        if (storageKey.contains("..") || storageKey.contains("/") || storageKey.contains("\\") || storageKey.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("Invalid evidence storage key.");
        }
        Path resolved = storageRoot.resolve(storageKey).normalize();
        if (!resolved.startsWith(storageRoot)) {
            throw new IllegalArgumentException("Invalid evidence storage path.");
        }
        return resolved;
    }

    private String sanitizeFileName(String originalFileName) {
        if (originalFileName == null || originalFileName.isBlank()) {
            throw new IllegalArgumentException("Original file name is required.");
        }
        if (originalFileName.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("Invalid file name.");
        }
        String baseName = Path.of(originalFileName.replace('\\', '/')).getFileName().toString().trim();
        String cleaned = baseName.replaceAll("[^A-Za-z0-9._-]", "_");
        if (cleaned.isBlank() || cleaned.equals(".") || cleaned.equals("..")) {
            throw new IllegalArgumentException("Invalid file name.");
        }
        if (cleaned.length() > 255) {
            cleaned = cleaned.substring(cleaned.length() - 255);
        }
        return cleaned;
    }

    private String normalizeContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            throw new IllegalArgumentException("File content type is required.");
        }
        String normalized = contentType.trim().toLowerCase(Locale.ROOT);
        int semicolon = normalized.indexOf(';');
        if (semicolon >= 0) {
            normalized = normalized.substring(0, semicolon).trim();
        }
        return normalized;
    }

    private String extractExtension(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        if (lastDot <= 0 || lastDot == fileName.length() - 1) {
            throw new IllegalArgumentException("Evidence file must include a valid file extension.");
        }
        return fileName.substring(lastDot + 1).toLowerCase(Locale.ROOT);
    }

    private void validateContentTypeAndExtension(String contentType, String extension) {
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("Unsupported evidence file type: " + contentType);
        }
        Set<String> validExtensions = ALLOWED_EXTENSIONS_BY_MIME.get(contentType);
        if (validExtensions == null || !validExtensions.contains(extension)) {
            throw new IllegalArgumentException(
                    "File extension '." + extension + "' does not match content type '" + contentType + "'."
            );
        }
    }

    private String computeChecksum(Path filePath) {
        try (InputStream in = Files.newInputStream(filePath)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (IOException | NoSuchAlgorithmException e) {
            throw new IllegalStateException("Failed to verify evidence file checksum.", e);
        }
    }

    public record StoredEvidenceFile(
            String originalFileName,
            String contentType,
            long fileSize,
            String storageKey,
            String fileChecksum
    ) {
    }
}
