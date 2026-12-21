package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.repository.UserRepository;
import edu.university.uemssrs.service.PublicReportService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * Public REST endpoints for report submission and case/report tracking.
 */
@RestController
@RequestMapping("/api")
public class PublicReportApiController {

    private final PublicReportService publicReportService;
    private final UserRepository userRepository;

    public PublicReportApiController(
            PublicReportService publicReportService,
            UserRepository userRepository) {
        this.publicReportService = publicReportService;
        this.userRepository = userRepository;
    }

    @PostMapping(value = "/reports/public", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> submitPublicJson(
            @RequestBody Map<String, Object> payload,
            Authentication authentication) {

        User currentUser = resolveOptionalUser(authentication);
        Map<String, Object> created = publicReportService.submitPublicReport(payload, null, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping(value = "/reports/public", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> submitPublicMultipart(
            @RequestPart("report") Map<String, Object> payload,
            @RequestPart(value = "files", required = false) MultipartFile[] files,
            Authentication authentication) {

        User currentUser = resolveOptionalUser(authentication);
        Map<String, Object> created = publicReportService.submitPublicReport(payload, files, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/cases/track")
    public ResponseEntity<Map<String, Object>> trackCase(@RequestBody Map<String, String> payload) {
        String caseReference = payload != null ? payload.get("caseReference") : null;
        String trackingSecret = payload != null ? payload.get("trackingSecret") : null;
        String accessToken = payload != null ? payload.get("accessToken") : null;
        String emailSessionToken = payload != null ? payload.get("emailSessionToken") : null;
        return ResponseEntity.ok(
                publicReportService.trackCase(caseReference, trackingSecret, accessToken, emailSessionToken)
        );
    }

    @PostMapping("/cases/track/messages")
    public ResponseEntity<Map<String, Object>> sendFollowUpMessage(@RequestBody Map<String, String> payload) {
        String caseReference = payload != null ? payload.get("caseReference") : null;
        String trackingSecret = payload != null ? payload.get("trackingSecret") : null;
        String accessToken = payload != null ? payload.get("accessToken") : null;
        String emailSessionToken = payload != null ? payload.get("emailSessionToken") : null;
        String message = payload != null ? payload.get("message") : null;
        return ResponseEntity.ok(
                publicReportService.sendFollowUpMessage(
                        caseReference,
                        trackingSecret,
                        accessToken,
                        emailSessionToken,
                        message
                )
        );
    }

    @PostMapping("/cases/track/resend-email")
    public ResponseEntity<Map<String, Object>> resendStatusEmail(@RequestBody Map<String, String> payload) {
        String caseReference = payload != null ? payload.get("caseReference") : null;
        String trackingSecret = payload != null ? payload.get("trackingSecret") : null;
        String accessToken = payload != null ? payload.get("accessToken") : null;
        String emailSessionToken = payload != null ? payload.get("emailSessionToken") : null;
        return ResponseEntity.ok(
                publicReportService.resendStatusEmail(
                        caseReference,
                        trackingSecret,
                        accessToken,
                        emailSessionToken
                )
        );
    }

    @PostMapping("/cases/track/email/request-code")
    public ResponseEntity<Map<String, Object>> requestEmailCode(@RequestBody Map<String, String> payload) {
        String caseReference = payload != null ? payload.get("caseReference") : null;
        String email = payload != null ? payload.get("email") : null;
        return ResponseEntity.ok(publicReportService.requestEmailVerificationCode(caseReference, email));
    }

    @PostMapping("/cases/track/email/verify")
    public ResponseEntity<Map<String, Object>> verifyEmailCode(@RequestBody Map<String, String> payload) {
        String caseReference = payload != null ? payload.get("caseReference") : null;
        String email = payload != null ? payload.get("email") : null;
        String code = payload != null ? payload.get("code") : null;
        return ResponseEntity.ok(publicReportService.verifyEmailCodeAndListReports(caseReference, email, code));
    }

    private User resolveOptionalUser(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return null;
        }
        return userRepository.findByUsernameAndEnabledTrue(authentication.getName()).orElse(null);
    }
}
