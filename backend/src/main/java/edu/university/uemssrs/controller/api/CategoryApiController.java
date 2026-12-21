package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.dto.response.CategoryResponse;
import edu.university.uemssrs.service.CaseCategoryService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoints for safeguarding report categories.
 */
@RestController
@RequestMapping("/api/categories")
public class CategoryApiController {

    private final CaseCategoryService caseCategoryService;

    public CategoryApiController(CaseCategoryService caseCategoryService) {
        this.caseCategoryService = caseCategoryService;
    }

    @GetMapping
    public ResponseEntity<List<CategoryResponse>> listActiveCategories() {
        return ResponseEntity.ok(caseCategoryService.getActiveCategoryResponses());
    }
}
