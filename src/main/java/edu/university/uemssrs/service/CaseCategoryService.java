package edu.university.uemssrs.service;

import edu.university.uemssrs.dto.mapper.CaseCategoryMapper;
import edu.university.uemssrs.dto.response.CategoryResponse;
import edu.university.uemssrs.entity.CaseCategory;
import edu.university.uemssrs.exception.DuplicateResourceException;
import edu.university.uemssrs.repository.CaseCategoryRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class CaseCategoryService {

    private final CaseCategoryRepository caseCategoryRepository;
    private final CaseCategoryMapper caseCategoryMapper;

    public CaseCategoryService(
            CaseCategoryRepository caseCategoryRepository,
            CaseCategoryMapper caseCategoryMapper) {
        this.caseCategoryRepository = caseCategoryRepository;
        this.caseCategoryMapper = caseCategoryMapper;
    }

    // Create a new category
    public CaseCategory createCategory(
            String name,
            String description) {

        validateName(name);
        validateDescription(description);

        String normalizedName = name.trim();

        if (caseCategoryRepository
                .existsByNameIgnoreCase(normalizedName)) {

            throw new DuplicateResourceException(
                    "A category with this name already exists."
            );
        }

        CaseCategory category = new CaseCategory();

        category.setName(normalizedName);
        category.setDescription(normalizeDescription(description));
        category.setActive(true);

        return caseCategoryRepository.save(category);
    }

    // Find category by ID
    @Transactional(readOnly = true)
    public CaseCategory findById(UUID categoryId) {

        validateId(categoryId);

        return getRequiredCategory(categoryId);
    }

    // Find category by name
    @Transactional(readOnly = true)
    public CaseCategory findByName(String name) {

        validateName(name);

        return caseCategoryRepository
                .findByNameIgnoreCase(name.trim())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Category not found: " + name
                ));
    }

    // Get all categories
    @Transactional(readOnly = true)
    public List<CaseCategory> getAllCategories() {

        return caseCategoryRepository
                .findAllByOrderByNameAsc();
    }

    // Get active categories
    @Transactional(readOnly = true)
    public List<CaseCategory> getActiveCategories() {

        return caseCategoryRepository
                .findByActiveTrueOrderByNameAsc();
    }

    // Get active category DTOs
    @Transactional(readOnly = true)
    public List<CategoryResponse> getActiveCategoryResponses() {

        return caseCategoryRepository
                .findByActiveTrueOrderByNameAsc()
                .stream()
                .map(caseCategoryMapper::toResponse)
                .toList();
    }

    // Get categories with pagination
    @Transactional(readOnly = true)
    public Page<CaseCategory> getAllCategories(Pageable pageable) {

        validatePageable(pageable);

        return caseCategoryRepository.findAll(pageable);
    }

    // Search categories by name
    @Transactional(readOnly = true)
    public List<CaseCategory> searchCategories(String keyword) {

        if (keyword == null || keyword.isBlank()) {
            throw new IllegalArgumentException(
                    "Search keyword cannot be empty."
            );
        }

        return caseCategoryRepository
                .findByNameContainingIgnoreCase(keyword.trim());
    }

    // Update category details
    public CaseCategory updateCategory(
            UUID categoryId,
            String name,
            String description) {

        validateId(categoryId);
        validateName(name);
        validateDescription(description);

        CaseCategory category = getRequiredCategory(categoryId);

        String normalizedName = name.trim();

        caseCategoryRepository
                .findByNameIgnoreCase(normalizedName)
                .ifPresent(existing -> {
                    if (!existing.getId().equals(categoryId)) {
                        throw new DuplicateResourceException(
                                "Another category already uses this name."
                        );
                    }
                });

        category.setName(normalizedName);
        category.setDescription(normalizeDescription(description));

        return caseCategoryRepository.save(category);
    }

    // Activate a category
    public CaseCategory activateCategory(UUID categoryId) {

        validateId(categoryId);

        CaseCategory category = getRequiredCategory(categoryId);

        category.activate();

        return caseCategoryRepository.save(category);
    }

    // Deactivate a category
    public CaseCategory deactivateCategory(UUID categoryId) {

        validateId(categoryId);

        CaseCategory category = getRequiredCategory(categoryId);

        category.deactivate();

        return caseCategoryRepository.save(category);
    }

    // Check whether a category exists
    @Transactional(readOnly = true)
    public boolean categoryExists(UUID categoryId) {

        validateId(categoryId);

        return caseCategoryRepository.existsById(categoryId);
    }

    // Check whether a category name exists
    @Transactional(readOnly = true)
    public boolean categoryNameExists(String name) {

        validateName(name);

        return caseCategoryRepository
                .existsByNameIgnoreCase(name.trim());
    }

    // Get required category
    private CaseCategory getRequiredCategory(UUID categoryId) {

        return caseCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Category not found: " + categoryId
                ));
    }

    // Validate category ID
    private void validateId(UUID categoryId) {

        if (categoryId == null) {
            throw new IllegalArgumentException(
                    "Category ID cannot be null."
            );
        }
    }

    // Validate category name
    private void validateName(String name) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Category name is required."
            );
        }

        if (name.trim().length() > 100) {
            throw new IllegalArgumentException(
                    "Category name cannot exceed 100 characters."
            );
        }
    }

    // Validate description
    private void validateDescription(String description) {

        if (description != null && description.length() > 1000) {
            throw new IllegalArgumentException(
                    "Description cannot exceed 1000 characters."
            );
        }
    }

    // Normalize optional description
    private String normalizeDescription(String description) {

        if (description == null || description.isBlank()) {
            return null;
        }

        return description.trim();
    }

    // Validate pagination
    private void validatePageable(Pageable pageable) {

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "Pagination information cannot be null."
            );
        }
    }
}