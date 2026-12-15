package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.dto.mapper.CaseCategoryMapper;
import edu.university.uemssrs.dto.request.CreateCategoryRequest;
import edu.university.uemssrs.dto.request.UpdateCategoryRequest;
import edu.university.uemssrs.dto.response.CategoryResponse;
import edu.university.uemssrs.entity.CaseCategory;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.security.ClientIpResolver;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.AuditEventService;
import edu.university.uemssrs.service.CaseCategoryService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * REST endpoints for safeguarding report categories.
 */
@RestController
@RequestMapping("/api/categories")
public class CategoryApiController {

    private final CaseCategoryService caseCategoryService;
    private final CaseCategoryMapper caseCategoryMapper;
    private final CurrentUserService currentUserService;
    private final AuditEventService auditEventService;

    public CategoryApiController(CaseCategoryService caseCategoryService) {
        this(caseCategoryService, null, null, null);
    }

    @Autowired
    public CategoryApiController(
            CaseCategoryService caseCategoryService,
            ObjectProvider<CaseCategoryMapper> caseCategoryMapperProvider,
            ObjectProvider<CurrentUserService> currentUserServiceProvider,
            ObjectProvider<AuditEventService> auditEventServiceProvider) {
        this.caseCategoryService = caseCategoryService;
        this.caseCategoryMapper = caseCategoryMapperProvider == null
                ? new CaseCategoryMapper()
                : caseCategoryMapperProvider.getIfAvailable(CaseCategoryMapper::new);
        this.currentUserService = currentUserServiceProvider == null
                ? null
                : currentUserServiceProvider.getIfAvailable();
        this.auditEventService = auditEventServiceProvider == null
                ? null
                : auditEventServiceProvider.getIfAvailable();
    }

    @GetMapping
    public ResponseEntity<List<CategoryResponse>> listActiveCategories() {
        return ResponseEntity.ok(caseCategoryService.getActiveCategoryResponses());
    }

    @GetMapping("/all")
    @PreAuthorize("hasAnyRole('INTAKE_OFFICER', 'CASE_MANAGER', 'SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<List<CategoryResponse>> listAllCategories() {
        List<CategoryResponse> categories = caseCategoryService.getAllCategories().stream()
                .map(caseCategoryMapper::toResponse)
                .toList();
        return ResponseEntity.ok(categories);
    }

    @PostMapping
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<CategoryResponse> createCategory(
            @Valid @RequestBody CreateCategoryRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        CaseCategory created = caseCategoryService.createCategory(
                request.getName(),
                request.getDescription()
        );
        recordAudit(authentication, "CATEGORY_CREATED", created, "Created category: " + created.getName(), httpRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(caseCategoryMapper.toResponse(created));
    }

    @PutMapping("/{categoryId}")
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<CategoryResponse> updateCategory(
            @PathVariable UUID categoryId,
            @Valid @RequestBody UpdateCategoryRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        CaseCategory updated = caseCategoryService.updateCategory(
                categoryId,
                request.getName(),
                request.getDescription()
        );
        recordAudit(authentication, "CATEGORY_UPDATED", updated, "Updated category: " + updated.getName(), httpRequest);
        return ResponseEntity.ok(caseCategoryMapper.toResponse(updated));
    }

    @PostMapping("/{categoryId}/activate")
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<CategoryResponse> activateCategory(
            @PathVariable UUID categoryId,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        CaseCategory updated = caseCategoryService.activateCategory(categoryId);
        recordAudit(authentication, "CATEGORY_ACTIVATED", updated, "Activated category: " + updated.getName(), httpRequest);
        return ResponseEntity.ok(caseCategoryMapper.toResponse(updated));
    }

    @PostMapping("/{categoryId}/deactivate")
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    public ResponseEntity<CategoryResponse> deactivateCategory(
            @PathVariable UUID categoryId,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        CaseCategory updated = caseCategoryService.deactivateCategory(categoryId);
        recordAudit(authentication, "CATEGORY_DEACTIVATED", updated, "Deactivated category: " + updated.getName(), httpRequest);
        return ResponseEntity.ok(caseCategoryMapper.toResponse(updated));
    }

    private void recordAudit(
            Authentication authentication,
            String action,
            CaseCategory category,
            String details,
            HttpServletRequest httpRequest) {
        if (auditEventService == null || currentUserService == null) {
            return;
        }
        User actor = currentUserService.getRequiredUser(authentication);
        auditEventService.recordEvent(
                actor,
                action,
                "CaseCategory",
                category.getId() != null ? category.getId().toString() : null,
                details,
                ClientIpResolver.resolve(httpRequest)
        );
    }
}
