package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.dto.mapper.DecisionMapper;
import edu.university.uemssrs.dto.request.RecordDecisionRequest;
import edu.university.uemssrs.dto.response.DecisionResponse;
import edu.university.uemssrs.entity.CaseReport;
import edu.university.uemssrs.entity.Decision;
import edu.university.uemssrs.entity.NotificationType;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.security.CaseAccessService;
import edu.university.uemssrs.security.ClientIpResolver;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.AuditEventService;
import edu.university.uemssrs.service.CaseReportService;
import edu.university.uemssrs.service.DecisionService;
import edu.university.uemssrs.service.NotificationService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Year;
import java.util.List;
import java.util.UUID;

/**
 * Restricted REST endpoints for formal safeguarding decisions and resolution records.
 */
@RestController
@RequestMapping("/api")
public class DecisionApiController {

    private final DecisionService decisionService;
    private final CaseReportService caseReportService;
    private final NotificationService notificationService;
    private final AuditEventService auditEventService;
    private final CurrentUserService currentUserService;
    private final CaseAccessService caseAccessService;
    private final DecisionMapper decisionMapper;

    public DecisionApiController(
            DecisionService decisionService,
            CaseReportService caseReportService,
            NotificationService notificationService,
            AuditEventService auditEventService,
            CurrentUserService currentUserService,
            CaseAccessService caseAccessService,
            DecisionMapper decisionMapper) {

        this.decisionService = decisionService;
        this.caseReportService = caseReportService;
        this.notificationService = notificationService;
        this.auditEventService = auditEventService;
        this.currentUserService = currentUserService;
        this.caseAccessService = caseAccessService;
        this.decisionMapper = decisionMapper;
    }

    @GetMapping("/cases/{caseId}/decisions")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'INVESTIGATOR', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR', 'AUDITOR')")
    public ResponseEntity<List<DecisionResponse>> getCaseDecisions(
            @PathVariable UUID caseId,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        caseAccessService.requireCaseReadAccess(caseId, currentUser, authentication);

        List<DecisionResponse> decisions = decisionService.getDecisionsByCase(caseId)
                .stream()
                .map(decisionMapper::toResponse)
                .toList();
        return ResponseEntity.ok(decisions);
    }

    @PostMapping("/cases/{caseId}/decisions")
    @PreAuthorize("hasAnyRole('DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<DecisionResponse> recordDecision(
            @PathVariable UUID caseId,
            @Valid @RequestBody RecordDecisionRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        User authority = currentUserService.getRequiredUser(authentication);
        String reference = (request.getDecisionReference() == null || request.getDecisionReference().isBlank())
                ? "BDU-DEC-" + Year.now().getValue() + "-" + UUID.randomUUID().toString()
                        .replace("-", "").substring(0, 8).toUpperCase()
                : request.getDecisionReference().trim();

        Decision recorded = decisionService.recordDecision(
                caseId,
                authority.getId(),
                request.getDecisionType(),
                request.getRationale(),
                reference,
                request.getAdministrativeNotes()
        );

        auditEventService.recordEvent(
                authority,
                "DECISION_RECORDED",
                "Decision",
                recorded.getId().toString(),
                "Recorded " + recorded.getDecisionType().name()
                        + " decision (" + recorded.getDecisionReference() + ") for case "
                        + recorded.getSafeguardingCase().getCaseReference(),
                ClientIpResolver.resolve(httpRequest)
        );

        List<CaseReport> linked = caseReportService.getReportsLinkedToCase(caseId);
        linked.stream()
                .map(CaseReport::getReport)
                .filter(r -> r != null && !r.isAnonymous() && r.getReporter() != null)
                .map(r -> r.getReporter().getId())
                .distinct()
                .forEach(reporterId -> notificationService.createNotification(
                        reporterId,
                        "Resolution Recorded (" + recorded.getSafeguardingCase().getCaseReference() + ")",
                        "A formal safeguarding decision (" + recorded.getDecisionReference()
                                + ") has been recorded for case " + recorded.getSafeguardingCase().getCaseReference() + ".",
                        NotificationType.DECISION_RECORDED
                ));

        return ResponseEntity.status(HttpStatus.CREATED).body(decisionMapper.toResponse(recorded));
    }

    @GetMapping("/decisions/reference/{decisionReference}")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'DECISION_AUTHORITY', 'SYSTEM_ADMINISTRATOR', 'AUDITOR')")
    public ResponseEntity<DecisionResponse> getDecisionByReference(@PathVariable String decisionReference) {
        Decision decision = decisionService.findByDecisionReference(decisionReference);
        return ResponseEntity.ok(decisionMapper.toResponse(decision));
    }
}
