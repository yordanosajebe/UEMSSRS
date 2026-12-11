package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.CaseCategory;
import edu.university.uemssrs.repository.CaseCategoryRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CaseCategoryRepositoryTests {

    @Autowired
    private CaseCategoryRepository caseCategoryRepository;

    @Autowired
    private EntityManager entityManager;

    private CaseCategory activeCategoryOne;
    private CaseCategory activeCategoryTwo;
    private CaseCategory inactiveCategoryOne;
    private CaseCategory inactiveCategoryTwo;

    private String unique;

    @BeforeEach
    void setUp() {

        unique = UUID.randomUUID().toString().substring(0, 8);

        activeCategoryOne = createCategory(
                "Child Safety " + unique,
                "Category for child safety reports.",
                true
        );

        activeCategoryTwo = createCategory(
                "Community Protection " + unique,
                "Category for community protection reports.",
                true
        );

        inactiveCategoryOne = createCategory(
                "Education Support " + unique,
                "Category for education-related reports.",
                false
        );

        inactiveCategoryTwo = createCategory(
                "Family Welfare " + unique,
                "Category for family welfare reports.",
                false
        );

        entityManager.flush();
        entityManager.clear();
    }

    private CaseCategory createCategory(
            String name,
            String description,
            boolean active
    ) {

        CaseCategory category = new CaseCategory();

        category.setName(name);
        category.setDescription(description);
        category.setActive(active);

        entityManager.persist(category);

        return category;
    }

    @Test
    void findByNameIgnoreCaseShouldReturnMatchingCategory() {

        String searchName = activeCategoryOne.getName()
                .toUpperCase(Locale.ROOT);

        var result = caseCategoryRepository.findByNameIgnoreCase(searchName);

        assertTrue(result.isPresent());
        assertEquals(
                activeCategoryOne.getId(),
                result.get().getId()
        );
    }

    @Test
    void existsByNameIgnoreCaseShouldReturnCorrectResult() {

        String existingName = activeCategoryOne.getName()
                .toUpperCase(Locale.ROOT);

        assertTrue(
                caseCategoryRepository.existsByNameIgnoreCase(existingName)
        );

        assertFalse(
                caseCategoryRepository.existsByNameIgnoreCase(
                        "Nonexistent Category " + unique
                )
        );
    }

    @Test
    void findByActiveTrueShouldReturnOnlyActiveCategories() {

        List<CaseCategory> categories =
                caseCategoryRepository.findByActiveTrue();

        assertNotNull(categories);

        assertTrue(
                categories.stream().allMatch(CaseCategory::isActive),
                "All returned categories should be active."
        );

        assertTrue(
                categories.stream().anyMatch(
                        category -> category.getId()
                                .equals(activeCategoryOne.getId())
                )
        );

        assertTrue(
                categories.stream().anyMatch(
                        category -> category.getId()
                                .equals(activeCategoryTwo.getId())
                )
        );
    }

    @Test
    void findByActiveTrueOrderByNameAscShouldReturnAlphabeticallySortedCategories() {

        List<CaseCategory> categories =
                caseCategoryRepository.findByActiveTrueOrderByNameAsc();

        assertNotNull(categories);

        assertFalse(categories.isEmpty());

        assertTrue(
                categories.stream().allMatch(CaseCategory::isActive)
        );

        assertTrue(
                categories.stream().anyMatch(
                        category -> category.getId()
                                .equals(activeCategoryOne.getId())
                )
        );

        assertTrue(
                categories.stream().anyMatch(
                        category -> category.getId()
                                .equals(activeCategoryTwo.getId())
                )
        );

        assertTrue(
                isAlphabeticallySorted(categories),
                "Active categories should be ordered alphabetically."
        );
    }

    @Test
    void findAllByOrderByNameAscShouldReturnAlphabeticallySortedCategories() {

        List<CaseCategory> categories =
                caseCategoryRepository.findAllByOrderByNameAsc();

        assertNotNull(categories);

        assertFalse(categories.isEmpty());

        assertTrue(
                categories.stream().anyMatch(
                        category -> category.getId()
                                .equals(activeCategoryOne.getId())
                )
        );

        assertTrue(
                categories.stream().anyMatch(
                        category -> category.getId()
                                .equals(inactiveCategoryOne.getId())
                )
        );

        assertTrue(
                isAlphabeticallySorted(categories),
                "All categories should be ordered alphabetically."
        );
    }

    @Test
    void findByNameContainingIgnoreCaseShouldReturnMatchingCategories() {

        String keyword = unique.substring(0, 4).toUpperCase(Locale.ROOT);

        List<CaseCategory> categories =
                caseCategoryRepository.findByNameContainingIgnoreCase(
                        keyword
                );

        assertNotNull(categories);

        assertFalse(categories.isEmpty());

        assertTrue(
                categories.stream().allMatch(
                        category -> category.getName()
                                .toLowerCase(Locale.ROOT)
                                .contains(keyword.toLowerCase(Locale.ROOT))
                )
        );

        assertTrue(
                categories.stream().anyMatch(
                        category -> category.getId()
                                .equals(activeCategoryOne.getId())
                )
        );
    }

    @Test
    void findByActiveShouldReturnCategoriesMatchingActiveStatus() {

        List<CaseCategory> activeCategories =
                caseCategoryRepository.findByActive(true);

        List<CaseCategory> inactiveCategories =
                caseCategoryRepository.findByActive(false);

        assertNotNull(activeCategories);
        assertNotNull(inactiveCategories);

        assertTrue(
                activeCategories.stream().allMatch(CaseCategory::isActive)
        );

        assertTrue(
                inactiveCategories.stream().noneMatch(CaseCategory::isActive)
        );

        assertTrue(
                activeCategories.stream().anyMatch(
                        category -> category.getId()
                                .equals(activeCategoryOne.getId())
                )
        );

        assertTrue(
                inactiveCategories.stream().anyMatch(
                        category -> category.getId()
                                .equals(inactiveCategoryOne.getId())
                )
        );
    }

    private boolean isAlphabeticallySorted(List<CaseCategory> categories) {

        return categories.stream()
                .map(CaseCategory::getName)
                .toList()
                .equals(
                        categories.stream()
                                .map(CaseCategory::getName)
                                .sorted(Comparator.naturalOrder())
                                .toList()
                );
    }

}