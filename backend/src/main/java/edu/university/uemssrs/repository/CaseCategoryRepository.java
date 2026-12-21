package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.CaseCategory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CaseCategoryRepository
        extends JpaRepository<CaseCategory, UUID> {

    // Find a category by its name
    Optional<CaseCategory> findByNameIgnoreCase(String name);

    // Check whether a category name already exists
    boolean existsByNameIgnoreCase(String name);

    // Retrieve all active categories
    List<CaseCategory> findByActiveTrue();

    // Retrieve active categories alphabetically
    List<CaseCategory> findByActiveTrueOrderByNameAsc();

    // Retrieve all categories alphabetically
    List<CaseCategory> findAllByOrderByNameAsc();

    // Search categories by name
    List<CaseCategory> findByNameContainingIgnoreCase(String keyword);

    // Retrieve categories by active status
    List<CaseCategory> findByActive(boolean active);
}