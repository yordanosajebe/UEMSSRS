package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.dto.mapper.CaseAssignmentMapper;
import edu.university.uemssrs.dto.mapper.CaseReportMapper;
import edu.university.uemssrs.dto.mapper.CaseStatusHistoryMapper;
import edu.university.uemssrs.dto.mapper.CommunicationMapper;
import edu.university.uemssrs.dto.mapper.DecisionMapper;
import edu.university.uemssrs.dto.mapper.EvidenceMapper;
import edu.university.uemssrs.dto.mapper.InvestigationActivityMapper;
import edu.university.uemssrs.dto.mapper.SafeguardingCaseMapper;
import edu.university.uemssrs.dto.response.CaseAssignmentResponse;
import edu.university.uemssrs.dto.response.CaseReportResponse;
import edu.university.uemssrs.dto.response.CaseResponse;
import edu.university.uemssrs.dto.response.CaseStatusHistoryResponse;
import edu.university.uemssrs.dto.response.CommunicationResponse;
import edu.university.uemssrs.dto.response.DecisionResponse;
import edu.university.uemssrs.dto.response.EvidenceResponse;
import edu.university.uemssrs.dto.response.InvestigationActivityResponse;
import edu.university.uemssrs.entity.AuditEvent;
import edu.university.uemssrs.entity.CaseAssignment;
import edu.university.uemssrs.entity.CaseStatus;
import edu.university.uemssrs.entity.CaseStatusHistory;
import edu.university.uemssrs.entity.Communication;
import edu.university.uemssrs.entity.Decision;
import edu.university.uemssrs.entity.DecisionType;
import edu.university.uemssrs.entity.EmailNotificationLog;
import edu.university.uemssrs.entity.Evidence;
import edu.university.uemssrs.entity.InvestigationActivity;
import edu.university.uemssrs.entity.InvestigationActivityType;
import edu.university.uemssrs.entity.NotificationType;
import edu.university.uemssrs.entity.Role;
import edu.university.uemssrs.entity.RoleName;
import edu.university.uemssrs.entity.SafeguardingCase;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.entity.UserRole;
import edu.university.uemssrs.exception.ResourceNotFoundException;
import edu.university.uemssrs.repository.CaseAssignmentRepository;
import edu.university.uemssrs.repository.RoleRepository;
import edu.university.uemssrs.repository.SafeguardingCaseRepository;
import edu.university.uemssrs.repository.UserRoleRepository;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.AuditEventService;
import edu.university.uemssrs.service.CaseAssignmentService;
import edu.university.uemssrs.service.CaseReportService;
import edu.university.uemssrs.service.CaseStatusHistoryService;
import edu.university.uemssrs.service.CaseStatusSyncService;
import edu.university.uemssrs.service.CommunicationService;
import edu.university.uemssrs.service.DecisionService;
import edu.university.uemssrs.service.EmailNotificationService;
import edu.university.uemssrs.service.EvidenceService;
import edu.university.uemssrs.service.EvidenceStorageService;
import edu.university.uemssrs.service.InvestigationActivityService;
import edu.university.uemssrs.service.NotificationService;
import edu.university.uemssrs.service.SafeguardingCaseService;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Staff REST endpoints for safeguarding case management, assignments,
 * investigation activities, decisions, communications, and evidence.
 */
@RestController
@RequestMapping("/api/cases")
@Transactional(readOnly = true)
public class CaseApiController {

    private final SafeguardingCaseService caseService;
    private final SafeguardingCaseRepository caseRepository;
    private final SafeguardingCaseMapper caseMapper;
    private final CaseAssignmentService assignmentService;
    private final CaseAssignmentRepository assignmentRepository;
    private final CaseAssignmentMapper assignmentMapper;
    private final CaseStatusHistoryService statusHistoryService;
    private final CaseStatusHistoryMapper statusHistoryMapper;
    private final CaseReportService caseReportService;
    private final CaseReportMapper caseReportMapper;
    private final InvestigationActivityService activityService;
    private final InvestigationActivityMapper activityMapper;
    private final DecisionService decisionService;
    private final DecisionMapper decisionMapper;
    private final CommunicationService communicationService;
    private final CommunicationMapper communicationMapper;
    private final EvidenceService evidenceService;
    private final EvidenceStorageService evidenceStorageService;
    private final EvidenceMapper evidenceMapper;
    private final CaseStatusSyncService caseStatusSyncService;
    private final EmailNotificationService emailNotificationService;
    private final NotificationService notificationService;
    private final AuditEventService auditEventService;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final CurrentUserService currentUserService;

    public CaseApiController(
            SafeguardingCaseService caseService,
            SafeguardingCaseRepository caseRepository,
            SafeguardingCaseMapper caseMapper,
            CaseAssignmentService assignmentService,
            CaseAssignmentRepository assignmentRepository,
            CaseAssignmentMapper assignmentMapper,
            CaseStatusHistoryService statusHistoryService,
            CaseStatusHistoryMapper statusHistoryMapper,
            CaseReportService caseReportService,
            CaseReportMapper caseReportMapper,
            InvestigationActivityService activityService,
            InvestigationActivityMapper activityMapper,
            DecisionService decisionService,
            DecisionMapper decisionMapper,
            CommunicationService communicationService,
            CommunicationMapper communicationMapper,
            EvidenceService evidenceService,
            EvidenceStorageService evidenceStorageService,
            EvidenceMapper evidenceMapper,
            CaseStatusSyncService caseStatusSyncService,
            EmailNotificationService emailNotificationService,
            NotificationService notificationService,
            AuditEventService auditEventService,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            CurrentUserService currentUserService) {
        this.caseService = caseService;
        this.caseRepository = caseRepository;
        this.caseMapper = caseMapper;
        this.assignmentService = assignmentService;
        this.assignmentRepository = assignmentRepository;
        this.assignmentMapper = assignmentMapper;
        this.statusHistoryService = statusHistoryService;
        this.statusHistoryMapper = statusHistoryMapper;
        this.caseReportService = caseReportService;
        this.caseReportMapper = caseReportMapper;
        this.activityService = activityService;
        this.activityMapper = activityMapper;
        this.decisionService = decisionService;
        this.decisionMapper = decisionMapper;
        this.communicationService = communicationService;
        this.communicationMapper = communicationMapper;
        this.evidenceService = evidenceService;
        this.evidenceStorageService = evidenceStorageService;
        this.evidenceMapper = evidenceMapper;
        this.caseStatusSyncService = caseStatusSyncService;
        this.emailNotificationService = emailNotificationService;
        this.notificationService = notificationService;
        this.auditEventService = auditEventService;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public ResponseEntity<List<CaseResponse>> getAllCases(Authentication authentication) {
        requireStaff(authentication);
        List<SafeguardingCase> list = caseService.getAllCases(PageRequest.of(0, 100)).getContent();
        return ResponseEntity.ok(list.stream().map(this::enrichCaseResponse).toList());
    }

    @GetMapping("/my-assigned")
    public ResponseEntity<List<CaseResponse>> getMyAssignedCases(Authentication authentication) {
        User user = requireStaff(authentication);
        List<CaseAssignment> assignments = assignmentService.getActiveAssignmentsByUser(user.getId());
        List<CaseResponse> cases = assignments.stream()
                .map(CaseAssignment::getSafeguardingCase)
                .distinct()
                .map(this::enrichCaseResponse)
                .toList();
        return ResponseEntity.ok(cases);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CaseResponse> getCase(
            @PathVariable String id,
            Authentication authentication) {
        requireStaff(authentication);
        SafeguardingCase sc = resolveCase(id);
        return ResponseEntity.ok(enrichCaseResponse(sc));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<CaseResponse> createCase(
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        User currentUser = requireStaff(authentication);
        SafeguardingCase created = caseService.createCase(
                payload.get("caseReference"),
                payload.get("title"),
                payload.get("summary")
        );
        recordAudit(currentUser, "CASE_CREATED", created.getId().toString(),
                "Created case " + created.getCaseReference());
        return ResponseEntity.status(HttpStatus.CREATED).body(enrichCaseResponse(created));
    }

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<CaseResponse> updateCase(
            @PathVariable String id,
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        User currentUser = requireStaff(authentication);
        SafeguardingCase sc = resolveCase(id);
        SafeguardingCase updated = caseService.updateCaseDetails(
                sc.getId(),
                payload.get("title"),
                payload.get("summary")
        );
        recordAudit(currentUser, "CASE_UPDATED", updated.getId().toString(),
                "Updated details for case " + updated.getCaseReference());
        return ResponseEntity.ok(enrichCaseResponse(updated));
    }

    @GetMapping("/{id}/assignments")
    public ResponseEntity<List<CaseAssignmentResponse>> getAssignments(
            @PathVariable String id,
            Authentication authentication) {
        requireStaff(authentication);
        SafeguardingCase sc = resolveCase(id);
        return ResponseEntity.ok(
                assignmentService.getAssignmentsByCase(sc.getId()).stream()
                        .map(assignmentMapper::toResponse)
                        .toList()
        );
    }

    @PostMapping("/{id}/assignments")
    @Transactional
    public ResponseEntity<CaseAssignmentResponse> assignOfficer(
            @PathVariable String id,
            @RequestBody Map<String, Object> payload,
            Authentication authentication) {
        User currentUser = requireStaff(authentication);
        SafeguardingCase sc = resolveCase(id);

        UUID assignedUserId = parseUuid(payload.get("assignedUserId"), "Assigned officer ID is required.");
        UUID roleId = payload.get("roleId") != null && !String.valueOf(payload.get("roleId")).isBlank()
                ? parseUuid(payload.get("roleId"), "Invalid role ID.")
                : resolveDefaultRoleForUser(assignedUserId);

        String notes = payload.get("assignmentNotes") != null
                ? String.valueOf(payload.get("assignmentNotes"))
                : (payload.get("assignmentReason") != null ? String.valueOf(payload.get("assignmentReason")) : "");

        // End previous active assignments for other officers if reassigning
        List<CaseAssignment> active = assignmentService.getActiveAssignmentsByCase(sc.getId());
        for (CaseAssignment existing : active) {
            if (!existing.getAssignedUser().getId().equals(assignedUserId)) {
                assignmentService.endAssignment(existing.getId(), currentUser.getId(), "Reassigned to another officer");
            } else {
                return ResponseEntity.ok(assignmentMapper.toResponse(existing));
            }
        }

        CaseAssignment created = assignmentService.assignCase(
                sc.getId(),
                assignedUserId,
                currentUser.getId(),
                roleId,
                notes
        );

        CaseStatus previousStatus = sc.getStatus();
        if (previousStatus == CaseStatus.OPEN) {
            statusHistoryService.changeCaseStatus(
                    sc.getId(),
                    CaseStatus.UNDER_REVIEW,
                    currentUser.getId(),
                    "Case assigned to officer for initial safeguarding review"
            );
            sc = caseService.findById(sc.getId());
            caseStatusSyncService.syncAndNotifyStatusChange(
                    sc,
                    previousStatus,
                    CaseStatus.UNDER_REVIEW,
                    "An authorized safeguarding officer has been assigned to review your report."
            );
        }

        notificationService.createNotification(
                assignedUserId,
                "New Case Assigned (" + sc.getCaseReference() + ")",
                sc.getCaseReference() + " — " + sc.getTitle() + " has been assigned to you.",
                NotificationType.CASE_ASSIGNED
        );
        recordAudit(currentUser, "CASE_ASSIGNED", sc.getId().toString(),
                "Assigned case " + sc.getCaseReference() + " to " + created.getAssignedUser().getUsername());

        return ResponseEntity.status(HttpStatus.CREATED).body(assignmentMapper.toResponse(created));
    }

    @PostMapping("/{id}/assignments/{assignmentId}/end")
    @Transactional
    public ResponseEntity<CaseAssignmentResponse> endAssignment(
            @PathVariable String id,
            @PathVariable UUID assignmentId,
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        User currentUser = requireStaff(authentication);
        resolveCase(id);
        CaseAssignment ended = assignmentService.endAssignment(
                assignmentId,
                currentUser.getId(),
                payload != null ? payload.get("reason") : "Assignment ended"
        );
        return ResponseEntity.ok(assignmentMapper.toResponse(ended));
    }

    @GetMapping("/{id}/status-history")
    public ResponseEntity<List<CaseStatusHistoryResponse>> getStatusHistory(
            @PathVariable String id,
            Authentication authentication) {
        requireStaff(authentication);
        SafeguardingCase sc = resolveCase(id);
        return ResponseEntity.ok(
                statusHistoryService.getCaseStatusHistory(sc.getId()).stream()
                        .map(statusHistoryMapper::toResponse)
                        .toList()
        );
    }

    @PatchMapping("/{id}/status")
    @Transactional
    public ResponseEntity<CaseStatusHistoryResponse> updateStatus(
            @PathVariable String id,
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        User currentUser = requireStaff(authentication);
        SafeguardingCase sc = resolveCase(id);
        CaseStatus previousStatus = sc.getStatus();

        String rawStatus = payload != null ? payload.get("newStatus") : null;
        if (rawStatus == null || rawStatus.isBlank()) {
            throw new IllegalArgumentException("New status is required.");
        }
        CaseStatus newStatus = CaseStatus.valueOf(rawStatus.trim().toUpperCase(Locale.ROOT));
        String reason = payload.get("changeReason");
        if (reason == null || reason.isBlank()) {
            reason = "Status updated via portal";
        }

        CaseStatusHistory history = statusHistoryService.changeCaseStatus(
                sc.getId(),
                newStatus,
                currentUser.getId(),
                reason
        );

        SafeguardingCase updatedCase = caseService.findById(sc.getId());
        caseStatusSyncService.syncAndNotifyStatusChange(updatedCase, previousStatus, newStatus, reason);

        recordAudit(currentUser, "CASE_STATUS_UPDATED", sc.getId().toString(),
                "Updated case " + sc.getCaseReference() + " status from " + previousStatus + " to " + newStatus);

        return ResponseEntity.ok(statusHistoryMapper.toResponse(history));
    }

    @GetMapping("/{id}/reports")
    public ResponseEntity<List<CaseReportResponse>> getLinkedReports(
            @PathVariable String id,
            Authentication authentication) {
        requireStaff(authentication);
        SafeguardingCase sc = resolveCase(id);
        return ResponseEntity.ok(
                caseReportService.getReportsLinkedToCase(sc.getId()).stream()
                        .map(caseReportMapper::toResponse)
                        .toList()
        );
    }

    @PostMapping("/{id}/reports/{reportId}")
    @Transactional
    public ResponseEntity<CaseReportResponse> linkReport(
            @PathVariable String id,
            @PathVariable UUID reportId,
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        User currentUser = requireStaff(authentication);
        SafeguardingCase sc = resolveCase(id);
        String reason = payload != null ? payload.get("linkingReason") : "Linked by officer";
        return ResponseEntity.status(HttpStatus.CREATED).body(
                caseReportMapper.toResponse(
                        caseReportService.linkReportToCase(sc.getId(), reportId, currentUser.getId(), reason)
                )
        );
    }

    @GetMapping("/{id}/activities")
    public ResponseEntity<List<InvestigationActivityResponse>> getActivities(
            @PathVariable String id,
            Authentication authentication) {
        requireStaff(authentication);
        SafeguardingCase sc = resolveCase(id);
        return ResponseEntity.ok(
                activityService.getActivitiesByCase(sc.getId()).stream()
                        .map(activityMapper::toResponse)
                        .toList()
        );
    }

    @PostMapping("/{id}/activities")
    @Transactional
    public ResponseEntity<InvestigationActivityResponse> recordActivity(
            @PathVariable String id,
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        User currentUser = requireStaff(authentication);
        SafeguardingCase sc = resolveCase(id);

        InvestigationActivityType type = InvestigationActivityType.FOLLOW_UP;
        if (payload.get("activityType") != null && !payload.get("activityType").isBlank()) {
            type = InvestigationActivityType.valueOf(payload.get("activityType").trim().toUpperCase(Locale.ROOT));
        }

        OffsetDateTime activityDate = OffsetDateTime.now();
        if (payload.get("activityDate") != null && !payload.get("activityDate").isBlank()) {
            try {
                activityDate = OffsetDateTime.parse(payload.get("activityDate").trim());
            } catch (Exception ignored) {
                activityDate = OffsetDateTime.now();
            }
        }

        InvestigationActivity saved = activityService.recordActivity(
                sc.getId(),
                currentUser.getId(),
                type,
                payload.get("description"),
                activityDate,
                payload.get("outcomeNotes")
        );

        recordAudit(currentUser, "INVESTIGATION_ACTIVITY_RECORDED", sc.getId().toString(),
                "Recorded " + type + " on case " + sc.getCaseReference());

        return ResponseEntity.status(HttpStatus.CREATED).body(activityMapper.toResponse(saved));
    }

    @GetMapping("/{id}/decisions")
    public ResponseEntity<List<DecisionResponse>> getDecisions(
            @PathVariable String id,
            Authentication authentication) {
        requireStaff(authentication);
        SafeguardingCase sc = resolveCase(id);
        return ResponseEntity.ok(
                decisionService.getDecisionsByCase(sc.getId()).stream()
                        .map(decisionMapper::toResponse)
                        .toList()
        );
    }

    @PostMapping("/{id}/decisions")
    @Transactional
    public ResponseEntity<DecisionResponse> recordDecision(
            @PathVariable String id,
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        User currentUser = requireStaff(authentication);
        SafeguardingCase sc = resolveCase(id);

        DecisionType decisionType = DecisionType.RESOLVED;
        if (payload.get("decisionType") != null && !payload.get("decisionType").isBlank()) {
            decisionType = DecisionType.valueOf(payload.get("decisionType").trim().toUpperCase(Locale.ROOT));
        }

        Decision saved = decisionService.recordDecision(
                sc.getId(),
                currentUser.getId(),
                decisionType,
                payload.get("rationale"),
                payload.get("decisionReference"),
                payload.get("administrativeNotes")
        );

        CaseStatus previousStatus = sc.getStatus();
        String decisionSummary = "Formal decision recorded (" + decisionType.name().replace('_', ' ') + "): "
                + (payload.get("rationale") != null ? payload.get("rationale").trim() : "Resolution completed.");

        if (previousStatus != CaseStatus.RESOLVED && previousStatus != CaseStatus.CLOSED) {
            statusHistoryService.changeCaseStatus(
                    sc.getId(),
                    CaseStatus.RESOLVED,
                    currentUser.getId(),
                    "Formal decision recorded: " + decisionType.name()
            );
            SafeguardingCase updated = caseService.findById(sc.getId());
            caseStatusSyncService.syncAndNotifyStatusChange(
                    updated,
                    previousStatus,
                    CaseStatus.RESOLVED,
                    decisionSummary
            );
        } else {
            caseStatusSyncService.syncAndNotifyStatusChange(
                    sc,
                    previousStatus,
                    previousStatus,
                    decisionSummary
            );
        }

        recordAudit(currentUser, "CASE_DECISION_RECORDED", sc.getId().toString(),
                "Recorded decision " + decisionType + " for case " + sc.getCaseReference());

        return ResponseEntity.status(HttpStatus.CREATED).body(decisionMapper.toResponse(saved));
    }

    @GetMapping("/{id}/communications")
    public ResponseEntity<List<CommunicationResponse>> getCommunications(
            @PathVariable String id,
            Authentication authentication) {
        requireStaff(authentication);
        SafeguardingCase sc = resolveCase(id);
        return ResponseEntity.ok(
                communicationService.getCommunicationsByCase(sc.getId(), PageRequest.of(0, 100))
                        .getContent()
                        .stream()
                        .map(communicationMapper::toResponse)
                        .toList()
        );
    }

    @PostMapping("/{id}/communications")
    @Transactional
    public ResponseEntity<CommunicationResponse> sendCommunication(
            @PathVariable String id,
            @RequestBody Map<String, Object> payload,
            Authentication authentication) {
        User currentUser = requireStaff(authentication);
        SafeguardingCase sc = resolveCase(id);

        UUID recipientId = null;
        if (payload.get("recipientId") != null && !String.valueOf(payload.get("recipientId")).isBlank()) {
            recipientId = parseUuid(payload.get("recipientId"), "Invalid recipient ID.");
        }
        String message = payload.get("message") != null ? String.valueOf(payload.get("message")) : "";
        boolean confidential = payload.get("confidential") == null
                || Boolean.parseBoolean(String.valueOf(payload.get("confidential")));

        Communication sent = communicationService.sendCommunication(
                sc.getId(),
                currentUser.getId(),
                recipientId,
                message,
                confidential
        );

        if (!confidential) {
            caseStatusSyncService.notifyReporterOfOfficerMessage(sc, message);
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(communicationMapper.toResponse(sent));
    }

    @GetMapping("/{id}/evidence")
    public ResponseEntity<List<EvidenceResponse>> getEvidence(
            @PathVariable String id,
            Authentication authentication) {
        requireStaff(authentication);
        SafeguardingCase sc = resolveCase(id);
        return ResponseEntity.ok(
                evidenceService.getEvidenceByCase(sc.getId()).stream()
                        .map(evidenceMapper::toResponse)
                        .toList()
        );
    }

    @PostMapping(value = "/{id}/evidence", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public ResponseEntity<EvidenceResponse> uploadEvidence(
            @PathVariable String id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "description", required = false) String description,
            Authentication authentication) {
        User currentUser = requireStaff(authentication);
        SafeguardingCase sc = resolveCase(id);

        EvidenceStorageService.StoredFile stored = evidenceStorageService.store(file, sc.getCaseReference());
        Evidence saved = evidenceService.registerEvidence(
                sc.getId(),
                currentUser.getId(),
                stored.originalFileName(),
                stored.contentType(),
                stored.fileSize(),
                stored.storageKey(),
                stored.checksum(),
                description
        );

        recordAudit(currentUser, "EVIDENCE_UPLOADED", sc.getId().toString(),
                "Uploaded evidence " + stored.originalFileName() + " to case " + sc.getCaseReference());

        return ResponseEntity.status(HttpStatus.CREATED).body(evidenceMapper.toResponse(saved));
    }

    @GetMapping("/{id}/evidence/{evidenceId}")
    public ResponseEntity<Resource> downloadEvidence(
            @PathVariable String id,
            @PathVariable UUID evidenceId,
            Authentication authentication) {
        User currentUser = requireStaff(authentication);
        SafeguardingCase sc = resolveCase(id);
        Evidence evidence = evidenceService.findById(evidenceId);
        if (!evidence.getSafeguardingCase().getId().equals(sc.getId())) {
            throw new ResourceNotFoundException("Evidence not found for this case.");
        }

        Resource resource = evidenceStorageService.loadAsResource(evidence.getStorageKey());
        recordAudit(currentUser, "EVIDENCE_DOWNLOADED", evidence.getId().toString(),
                "Downloaded evidence " + evidence.getOriginalFileName() + " from case " + sc.getCaseReference());

        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        try {
            mediaType = MediaType.parseMediaType(evidence.getContentType());
        } catch (Exception ignored) {
        }

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + evidence.getOriginalFileName().replace("\"", "") + "\"")
                .body(resource);
    }

    @GetMapping("/{id}/email-logs")
    public ResponseEntity<List<Map<String, Object>>> getEmailLogsForCase(
            @PathVariable String id,
            Authentication authentication) {
        requireStaff(authentication);
        SafeguardingCase sc = resolveCase(id);
        List<EmailNotificationLog> logs = emailNotificationService.getLogsForCase(sc.getCaseReference());
        List<Map<String, Object>> result = new ArrayList<>();
        for (EmailNotificationLog log : logs) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", log.getId());
            item.put("recipientEmail", log.getRecipientEmail());
            item.put("subject", log.getSubject());
            item.put("reportStatus", log.getReportStatus());
            item.put("deliveryStatus", log.getDeliveryStatus());
            item.put("sentAt", log.getSentAt());
            result.add(item);
        }
        return ResponseEntity.ok(result);
    }

    private CaseResponse enrichCaseResponse(SafeguardingCase sc) {
        CaseResponse response = caseMapper.toResponse(sc);
        List<CaseAssignment> active = assignmentRepository.findBySafeguardingCase_IdAndActiveTrue(sc.getId());
        if (!active.isEmpty()) {
            User officer = active.get(0).getAssignedUser();
            if (officer != null) {
                response.setAssignedUserId(officer.getId());
                response.setAssignedUsername(officer.getUsername());
                String fullName = (officer.getFirstName() + " " + officer.getLastName()).trim();
                response.setAssignedOfficerName(fullName.isEmpty() ? officer.getUsername() : fullName);
            }
        }
        return response;
    }

    private SafeguardingCase resolveCase(String idOrReference) {
        if (idOrReference == null || idOrReference.isBlank()) {
            throw new IllegalArgumentException("Case identifier is required.");
        }
        String trimmed = idOrReference.trim();
        try {
            UUID uuid = UUID.fromString(trimmed);
            return caseRepository.findById(uuid)
                    .orElseThrow(() -> new ResourceNotFoundException("Case not found: " + trimmed));
        } catch (IllegalArgumentException ignored) {
            return caseRepository.findByCaseReferenceIgnoreCase(trimmed)
                    .orElseThrow(() -> new ResourceNotFoundException("Case not found: " + trimmed));
        }
    }

    private UUID resolveDefaultRoleForUser(UUID userId) {
        List<UserRole> roles = userRoleRepository.findByUser_IdAndActiveTrue(userId);
        if (!roles.isEmpty()) {
            return roles.get(0).getRole().getId();
        }
        Role fallback = roleRepository.findByName(RoleName.CASE_MANAGER)
                .or(() -> roleRepository.findByName(RoleName.INVESTIGATOR))
                .orElseThrow(() -> new IllegalStateException("Default officer role not found."));
        return fallback.getId();
    }

    private User requireStaff(Authentication authentication) {
        User user = currentUserService.getRequiredUser(authentication);
        if (!currentUserService.isStaff(authentication)) {
            throw new AccessDeniedException("Only authorized university staff can access cases.");
        }
        return user;
    }

    private UUID parseUuid(Object value, String message) {
        if (value == null || String.valueOf(value).isBlank()) {
            throw new IllegalArgumentException(message);
        }
        try {
            return UUID.fromString(String.valueOf(value).trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(message);
        }
    }

    private void recordAudit(User user, String action, String entityId, String details) {
        AuditEvent event = new AuditEvent();
        event.setUser(user);
        event.setAction(action);
        event.setEntityType("SafeguardingCase");
        event.setEntityId(entityId);
        event.setDetails(details);
        auditEventService.save(event);
    }
}
