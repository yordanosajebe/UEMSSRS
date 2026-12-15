package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.dto.mapper.CommunicationMapper;
import edu.university.uemssrs.dto.mapper.InvestigationActivityMapper;
import edu.university.uemssrs.dto.request.RecordInvestigationActivityRequest;
import edu.university.uemssrs.dto.request.SendCommunicationRequest;
import edu.university.uemssrs.dto.response.CommunicationResponse;
import edu.university.uemssrs.dto.response.InvestigationActivityResponse;
import edu.university.uemssrs.dto.response.PageResponse;
import edu.university.uemssrs.entity.Communication;
import edu.university.uemssrs.entity.InvestigationActivity;
import edu.university.uemssrs.entity.NotificationType;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.security.CaseAccessService;
import edu.university.uemssrs.security.ClientIpResolver;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.AuditEventService;
import edu.university.uemssrs.service.CommunicationService;
import edu.university.uemssrs.service.InvestigationActivityService;
import edu.university.uemssrs.service.NotificationService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Restricted REST endpoints for investigation progress logs and confidential case communications.
 */
@RestController
@RequestMapping("/api")
public class InvestigationApiController {

    private static final int MAX_PAGE_SIZE = 50;

    private final InvestigationActivityService activityService;
    private final CommunicationService communicationService;
    private final NotificationService notificationService;
    private final AuditEventService auditEventService;
    private final CurrentUserService currentUserService;
    private final CaseAccessService caseAccessService;
    private final InvestigationActivityMapper activityMapper;
    private final CommunicationMapper communicationMapper;

    public InvestigationApiController(
            InvestigationActivityService activityService,
            CommunicationService communicationService,
            NotificationService notificationService,
            AuditEventService auditEventService,
            CurrentUserService currentUserService,
            CaseAccessService caseAccessService,
            InvestigationActivityMapper activityMapper,
            CommunicationMapper communicationMapper) {

        this.activityService = activityService;
        this.communicationService = communicationService;
        this.notificationService = notificationService;
        this.auditEventService = auditEventService;
        this.currentUserService = currentUserService;
        this.caseAccessService = caseAccessService;
        this.activityMapper = activityMapper;
        this.communicationMapper = communicationMapper;
    }

    @GetMapping("/cases/{caseId}/activities")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR', 'AUDITOR')")
    public ResponseEntity<PageResponse<InvestigationActivityResponse>> getCaseActivities(
            @PathVariable UUID caseId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        caseAccessService.requireCaseReadAccess(caseId, currentUser, authentication);

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "activityDate")
        );

        Page<InvestigationActivityResponse> activities = activityService
                .getActivitiesByCase(caseId, pageable)
                .map(activityMapper::toResponse);

        return ResponseEntity.ok(new PageResponse<>(activities));
    }

    @PostMapping("/cases/{caseId}/activities")
    @PreAuthorize("hasAnyRole('INVESTIGATOR', 'CASE_MANAGER', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<InvestigationActivityResponse> recordActivity(
            @PathVariable UUID caseId,
            @Valid @RequestBody RecordInvestigationActivityRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User officer = currentUserService.getRequiredUser(authentication);
        caseAccessService.requireCaseInvestigationWriteAccess(caseId, officer, authentication);

        OffsetDateTime activityDate = request.getActivityDate() != null
                ? request.getActivityDate()
                : OffsetDateTime.now();

        InvestigationActivity recorded = activityService.recordActivity(
                caseId,
                officer.getId(),
                request.getActivityType(),
                request.getDescription(),
                activityDate,
                request.getOutcomeNotes()
        );

        auditEventService.recordEvent(
                officer,
                "INVESTIGATION_ACTIVITY_RECORDED",
                "InvestigationActivity",
                recorded.getId().toString(),
                "Recorded " + recorded.getActivityType().name()
                        + " activity on case " + recorded.getSafeguardingCase().getCaseReference(),
                ClientIpResolver.resolve(httpRequest)
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(activityMapper.toResponse(recorded));
    }

    @GetMapping("/cases/{caseId}/communications")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<PageResponse<CommunicationResponse>> getCaseCommunications(
            @PathVariable UUID caseId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        caseAccessService.requireCaseCommunicationAccess(caseId, currentUser, authentication);

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "sentAt")
        );

        Page<Communication> rawPage = communicationService.getCommunicationsByCase(caseId, pageable);
        boolean isManagerOrAdmin = caseAccessService.isCaseManagerOrAdmin(authentication);

        // Privacy safeguard: confidential directed messages are only visible to sender, recipient, or case managers/admins.
        List<CommunicationResponse> filtered = rawPage.getContent().stream()
                .filter(c -> isVisibleToUser(c, currentUser.getId(), isManagerOrAdmin))
                .map(communicationMapper::toResponse)
                .toList();

        Page<CommunicationResponse> responsePage = new PageImpl<>(filtered, pageable, rawPage.getTotalElements());
        return ResponseEntity.ok(new PageResponse<>(responsePage));
    }

    @PostMapping("/cases/{caseId}/communications")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<CommunicationResponse> sendCommunication(
            @PathVariable UUID caseId,
            @Valid @RequestBody SendCommunicationRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User sender = currentUserService.getRequiredUser(authentication);
        caseAccessService.requireCaseCommunicationAccess(caseId, sender, authentication);

        Communication sent = communicationService.sendCommunication(
                caseId,
                sender.getId(),
                request.getRecipientId(),
                request.getMessage(),
                request.isConfidential()
        );

        auditEventService.recordEvent(
                sender,
                "COMMUNICATION_SENT",
                "Communication",
                sent.getId().toString(),
                "Sent " + (sent.isConfidential() ? "confidential " : "")
                        + "communication on case " + sent.getSafeguardingCase().getCaseReference(),
                ClientIpResolver.resolve(httpRequest)
        );

        if (sent.getRecipient() != null) {
            notificationService.createNotification(
                    sent.getRecipient().getId(),
                    "Case Communication (" + sent.getSafeguardingCase().getCaseReference() + ")",
                    "A new " + (sent.isConfidential() ? "confidential " : "")
                            + "message was posted for case " + sent.getSafeguardingCase().getCaseReference() + ".",
                    NotificationType.INFORMATION_REQUESTED
            );
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(communicationMapper.toResponse(sent));
    }

    @PostMapping("/communications/{communicationId}/read")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<CommunicationResponse> markCommunicationRead(
            @PathVariable UUID communicationId,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        Communication comm = communicationService.findById(communicationId);
        caseAccessService.requireCaseCommunicationAccess(comm.getSafeguardingCase().getId(), currentUser, authentication);

        if (comm.getRecipient() != null
                && !comm.getRecipient().getId().equals(currentUser.getId())
                && !caseAccessService.isCaseManagerOrAdmin(authentication)) {
            throw new AccessDeniedException("Only the intended recipient can mark this message as read.");
        }

        Communication updated = communicationService.markCommunicationAsRead(communicationId);
        return ResponseEntity.ok(communicationMapper.toResponse(updated));
    }

    @PostMapping("/communications/{communicationId}/archive")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<CommunicationResponse> archiveCommunication(
            @PathVariable UUID communicationId,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        Communication comm = communicationService.findById(communicationId);
        boolean isManagerOrAdmin = caseAccessService.isCaseManagerOrAdmin(authentication);
        if (!isVisibleToUser(comm, currentUser.getId(), isManagerOrAdmin)) {
            throw new AccessDeniedException("You do not have permission to archive this communication.");
        }

        Communication archived = communicationService.archiveCommunication(communicationId);
        return ResponseEntity.ok(communicationMapper.toResponse(archived));
    }

    private boolean isVisibleToUser(Communication comm, UUID userId, boolean isManagerOrAdmin) {
        if (!comm.isConfidential() || isManagerOrAdmin) {
            return true;
        }
        boolean isSender = comm.getSender() != null && userId.equals(comm.getSender().getId());
        boolean isRecipient = comm.getRecipient() == null || userId.equals(comm.getRecipient().getId());
        return isSender || isRecipient;
    }
}
