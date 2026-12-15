package edu.university.uemssrs.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "evidence",
        indexes = {
                @Index(name = "idx_evidence_case", columnList = "case_id"),
                @Index(name = "idx_evidence_report", columnList = "report_id"),
                @Index(name = "idx_evidence_uploader", columnList = "uploaded_by_id")
        }
)
public class Evidence {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Safeguarding case associated with this evidence (nullable if attached directly to a report before case creation)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id")
    private SafeguardingCase safeguardingCase;

    // Optional report associated with this evidence
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_id")
    private Report report;

    // User who uploaded the evidence (nullable for anonymous report evidence attachments)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by_id")
    private User uploadedBy;

    // Original name of the uploaded file
    @Column(name = "original_file_name", nullable = false, length = 255)
    private String originalFileName;

    // MIME content type of the file
    @Column(name = "content_type", nullable = false, length = 150)
    private String contentType;

    // File size measured in bytes
    @Column(name = "file_size", nullable = false)
    private Long fileSize;

    // Unique reference to the file in secure storage
    @Column(name = "storage_key", nullable = false, unique = true, length = 500)
    private String storageKey;

    // Optional cryptographic checksum for integrity verification
    @Column(name = "file_checksum", length = 128)
    private String fileChecksum;

    // Description of the evidence
    @Column(length = 1000)
    private String description;

    // Date and time when evidence was uploaded
    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private OffsetDateTime uploadedAt;

    // Current evidence record status
    @Enumerated(EnumType.STRING)
    @Column(name = "evidence_status", nullable = false, length = 30)
    private EvidenceStatus status = EvidenceStatus.ACTIVE;

    public Evidence() {
    }

    // Automatically set upload time
    @PrePersist
    protected void onCreate() {
        if (uploadedAt == null) {
            uploadedAt = OffsetDateTime.now();
        }
    }

    // Mark evidence as archived
    public void archive() {
        if (status == EvidenceStatus.ARCHIVED) {
            throw new IllegalStateException(
                    "This evidence has already been archived."
            );
        }

        this.status = EvidenceStatus.ARCHIVED;
    }

    // Getters and setters

    public UUID getId() {
        return id;
    }

    public SafeguardingCase getSafeguardingCase() {
        return safeguardingCase;
    }

    public void setSafeguardingCase(SafeguardingCase safeguardingCase) {
        this.safeguardingCase = safeguardingCase;
    }

    public Report getReport() {
        return report;
    }

    public void setReport(Report report) {
        this.report = report;
    }

    public User getUploadedBy() {
        return uploadedBy;
    }

    public void setUploadedBy(User uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    public String getOriginalFileName() {
        return originalFileName;
    }

    public void setOriginalFileName(String originalFileName) {
        this.originalFileName = originalFileName;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public void setStorageKey(String storageKey) {
        this.storageKey = storageKey;
    }

    public String getFileChecksum() {
        return fileChecksum;
    }

    public void setFileChecksum(String fileChecksum) {
        this.fileChecksum = fileChecksum;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public OffsetDateTime getUploadedAt() {
        return uploadedAt;
    }

    public EvidenceStatus getStatus() {
        return status;
    }
}