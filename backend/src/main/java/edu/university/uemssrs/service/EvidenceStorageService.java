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
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class EvidenceStorageService {

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            ".pdf", ".jpg", ".jpeg", ".png", ".docx"
    );

    private final Path storageRoot;

    public EvidenceStorageService(
            @Value("${uemssrs.storage.evidence-dir:./uploads/evidence}") String evidenceDir) {
        this.storageRoot = Paths.get(evidenceDir).toAbsolutePath().normalize();
    }

    public StoredFile store(MultipartFile file, String caseReference) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Evidence file cannot be empty.");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("Evidence file exceeds the 10 MB limit.");
        }

        String originalName = sanitizeFilename(file.getOriginalFilename());
        String extension = extractExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Unsupported evidence file type: " + originalName);
        }

        String safeCaseDir = (caseReference == null || caseReference.isBlank())
                ? "general"
                : caseReference.replaceAll("[^A-Za-z0-9_-]", "_");
        String storageKey = safeCaseDir + "/" + UUID.randomUUID() + extension;

        try {
            Path targetPath = storageRoot.resolve(storageKey).normalize();
            if (!targetPath.startsWith(storageRoot)) {
                throw new IllegalArgumentException("Invalid storage path.");
            }
            Files.createDirectories(targetPath.getParent());
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
            String checksum = computeSha256(targetPath);
            String contentType = (file.getContentType() == null || file.getContentType().isBlank())
                    ? "application/octet-stream"
                    : file.getContentType();

            return new StoredFile(
                    originalName,
                    contentType,
                    file.getSize(),
                    storageKey,
                    checksum
            );
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store evidence file.", ex);
        }
    }

    public Resource loadAsResource(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new IllegalArgumentException("Storage key is required.");
        }
        try {
            Path targetPath = storageRoot.resolve(storageKey).normalize();
            if (!targetPath.startsWith(storageRoot)) {
                throw new IllegalArgumentException("Invalid storage key.");
            }
            Resource resource = new UrlResource(targetPath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new IllegalArgumentException("Evidence file could not be read.");
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new IllegalArgumentException("Invalid evidence file location.", ex);
        }
    }

    private String sanitizeFilename(String name) {
        if (name == null || name.isBlank()) {
            return "evidence.bin";
        }
        String base = Paths.get(name).getFileName().toString().trim();
        return base.isEmpty() ? "evidence.bin" : base;
    }

    private String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0) {
            return "";
        }
        return filename.substring(dot).toLowerCase(Locale.ROOT);
    }

    private String computeSha256(Path filePath) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = Files.readAllBytes(filePath);
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException | IOException ex) {
            return null;
        }
    }

    public record StoredFile(
            String originalFileName,
            String contentType,
            long fileSize,
            String storageKey,
            String checksum) {
    }
}
