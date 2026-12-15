package edu.university.uemssrs.dto.response;

import edu.university.uemssrs.entity.CaseStatus;
import edu.university.uemssrs.entity.DecisionType;
import edu.university.uemssrs.entity.ReportStatus;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Privacy-safe tracking view returned when looking up a report by reference and tracking code.
 * Never exposes reporter identity, internal officer identities, or confidential investigation notes.
 */
public class ReportTrackingResponse {

    private String reportReference;
    private String title;
    private String categoryName;
    private boolean anonymous;
    private ReportStatus status;
    private OffsetDateTime submittedAt;
    private OffsetDateTime lastUpdated;
    private String publicMessage;
    private List<LinkedCaseSummary> linkedCases;
    private List<TrackingMessageSummary> messages;

    public ReportTrackingResponse() {
    }

    public String getReportReference() {
        return reportReference;
    }

    public void setReportReference(String reportReference) {
        this.reportReference = reportReference;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public boolean isAnonymous() {
        return anonymous;
    }

    public void setAnonymous(boolean anonymous) {
        this.anonymous = anonymous;
    }

    public ReportStatus getStatus() {
        return status;
    }

    public void setStatus(ReportStatus status) {
        this.status = status;
    }

    public OffsetDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(OffsetDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public OffsetDateTime getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(OffsetDateTime lastUpdated) {
        this.lastUpdated = lastUpdated;
    }

    public String getPublicMessage() {
        return publicMessage;
    }

    public void setPublicMessage(String publicMessage) {
        this.publicMessage = publicMessage;
    }

    public List<LinkedCaseSummary> getLinkedCases() {
        return linkedCases;
    }

    public void setLinkedCases(List<LinkedCaseSummary> linkedCases) {
        this.linkedCases = linkedCases;
    }

    public List<TrackingMessageSummary> getMessages() {
        return messages;
    }

    public void setMessages(List<TrackingMessageSummary> messages) {
        this.messages = messages;
    }

    public record LinkedCaseSummary(
            String caseReference,
            CaseStatus caseStatus,
            OffsetDateTime updatedAt,
            List<DecisionSummary> decisions
    ) {
    }

    public record DecisionSummary(
            DecisionType decisionType,
            String decisionReference,
            OffsetDateTime decidedAt
    ) {
    }

    public record TrackingMessageSummary(
            UUID id,
            String sender,
            OffsetDateTime date,
            String text
    ) {
    }
}
