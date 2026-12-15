package edu.university.uemssrs.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class EvidenceStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void storeAndLoadValidEvidenceVerifiesSha256Checksum() throws Exception {
        EvidenceStorageService storageService = new EvidenceStorageService(tempDir.toString());

        byte[] content = "%PDF-1.4\nConfidential witness statement\n".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "../../witness statement.pdf",
                "application/pdf",
                content
        );

        EvidenceStorageService.StoredEvidenceFile stored = storageService.store(file);

        assertEquals("witness_statement.pdf", stored.originalFileName());
        assertEquals("application/pdf", stored.contentType());
        assertEquals(content.length, stored.fileSize());
        assertTrue(stored.storageKey().startsWith("EVD-"));
        assertTrue(stored.storageKey().endsWith(".pdf"));
        assertEquals(64, stored.fileChecksum().length());

        Resource loaded = storageService.loadAsResource(stored.storageKey(), stored.fileChecksum());
        assertTrue(loaded.exists());
        try (var in = loaded.getInputStream()) {
            assertArrayEquals(content, in.readAllBytes());
        }

        // Tampering with stored file fails integrity check
        Path storedPath = tempDir.resolve(stored.storageKey());
        Files.writeString(storedPath, "TAMPERED");
        assertThrows(
                IllegalStateException.class,
                () -> storageService.loadAsResource(stored.storageKey(), stored.fileChecksum())
        );
    }

    @Test
    void rejectDisallowedContentTypesAndExtensionMismatches() {
        EvidenceStorageService storageService = new EvidenceStorageService(tempDir.toString());

        MockMultipartFile htmlFile = new MockMultipartFile(
                "file",
                "payload.html",
                "text/html",
                "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8)
        );
        assertThrows(IllegalArgumentException.class, () -> storageService.store(htmlFile));

        MockMultipartFile mismatchedFile = new MockMultipartFile(
                "file",
                "script.exe",
                "application/pdf",
                "MZ".getBytes(StandardCharsets.UTF_8)
        );
        assertThrows(IllegalArgumentException.class, () -> storageService.store(mismatchedFile));
    }
}
