package edu.university.uemssrs.dto.mapper;

import edu.university.uemssrs.dto.response.CategoryResponse;
import edu.university.uemssrs.entity.CaseCategory;
import org.springframework.stereotype.Component;

@Component
public class CaseCategoryMapper {

    public CategoryResponse toResponse(CaseCategory category) {

        if (category == null) {
            return null;
        }

        CategoryResponse response = new CategoryResponse();

        response.setId(category.getId());
        response.setName(category.getName());
        response.setDescription(category.getDescription());
        response.setActive(category.isActive());
        response.setCreatedAt(category.getCreatedAt());
        response.setUpdatedAt(category.getUpdatedAt());

        return response;
    }
}
