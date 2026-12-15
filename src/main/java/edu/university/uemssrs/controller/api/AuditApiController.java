package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.dto.mapper.AuditEventMapper;
import edu.university.uemssrs.dto.response.AuditEventResponse;
import edu.university.uemssrs.dto.response.PageResponse;
import edu.university.uemssrs.entity.AuditEvent;
import edu.university.uemssrs.service.AuditEventService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Restricted REST endpoints for querying institutional safeguarding audit logs.
 */
@RestController
@RequestMapping("/api/audit-events")
@PreAuthorize("hasAnyRole('AUDITOR', 'SYSTEM_ADMINISTRATOR')")
public class AuditApiController {

    private static final int MAX_PAGE_SIZE = 100;

    private final AuditEventService auditEventService;
    private final AuditEventMapper auditEventMapper;

    public AuditApiController(
            AuditEventService auditEventService,
            AuditEventMapper auditEventMapper) {

        this.auditEventService = auditEventService;
        this.auditEventMapper = auditEventMapper;
    }

    @GetMapping
    public ResponseEntity<PageResponse<AuditEventResponse>> queryAuditEvents(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String entityId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime endDate) {

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "occurredAt")
        );

        Page<AuditEvent> events;
        if (entityType != null && !entityType.isBlank() && entityId != null && !entityId.isBlank()) {
            List<AuditEvent> list = auditEventService.findByEntity(entityType.trim(), entityId.trim());
            int start = (int) Math.min(pageable.getOffset(), list.size());
            int end = (int) Math.min(start + pageable.getPageSize(), list.size());
            events = new PageImpl<>(list.subList(start, end), pageable, list.size());
        } else if (userId != null && startDate != null && endDate != null) {
            events = auditEventService.findByUserAndDateRange(userId, startDate, endDate, pageable);
        } else if (startDate != null && endDate != null) {
            events = auditEventService.findByDateRange(startDate, endDate, pageable);
        } else if (userId != null) {
            events = auditEventService.findByUserId(userId, pageable);
        } else if (action != null && !action.isBlank()) {
            events = auditEventService.findByAction(action.trim(), pageable);
        } else if (entityType != null && !entityType.isBlank()) {
            events = auditEventService.findByEntityType(entityType.trim(), pageable);
        } else {
            events = auditEventService.findAll(pageable);
        }

        return ResponseEntity.ok(new PageResponse<>(events.map(auditEventMapper::toResponse)));
    }
}
