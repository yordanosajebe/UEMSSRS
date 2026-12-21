package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.dto.request.SubmitReportRequest;
import edu.university.uemssrs.dto.response.PageResponse;
import edu.university.uemssrs.dto.response.ReportResponse;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.ReportService;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST endpoints for submitting and retrieving reports.
 */
@RestController
@RequestMapping("/api/reports")
public class ReportApiController {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    private final ReportService reportService;
    private final CurrentUserService currentUserService;

    public ReportApiController(
            ReportService reportService,
            CurrentUserService currentUserService) {

        this.reportService = reportService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<ReportResponse>> getMyReports(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "submittedAt")
        );

        Page<ReportResponse> reports = reportService.getReportResponsesByReporter(
                currentUser.getId(),
                pageable
        );

        return ResponseEntity.ok(new PageResponse<>(reports));
    }

    @GetMapping("/{reportId}")
    public ResponseEntity<ReportResponse> getReport(
            @PathVariable UUID reportId,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        boolean isStaff = currentUserService.isStaff(authentication);

        ReportResponse report = reportService.getReportResponseForUser(
                reportId,
                currentUser.getId(),
                isStaff
        );

        return ResponseEntity.ok(report);
    }

    @PostMapping
    public ResponseEntity<ReportResponse> submitReport(
            @Valid @RequestBody SubmitReportRequest request,
            Authentication authentication) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        ReportResponse created = reportService.submitReport(request, currentUser.getId());

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
