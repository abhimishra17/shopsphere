package com.shopsphere.category;

import com.shopsphere.category.dto.CategoryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;

    /**
     * Returns the full category hierarchy as a recursive tree.
     */
    @Transactional(readOnly = true)
    public List<CategoryResponse> getCategoryTree() {
        // Fetch only the root categories (parent_id IS NULL)
        List<Category> rootCategories = categoryRepository.findByParentIsNullAndActiveTrueOrderByDisplayOrderAsc();

        // Recursively convert them to DTOs
        return rootCategories.stream()
                .map(this::mapToTreeDto)
                .collect(Collectors.toList());
    }

    /**
     * Returns a flat list of all active categories (useful for dropdown selectors).
     */
    @Transactional(readOnly = true)
    public List<CategoryResponse> getAllActiveFlat() {
        return categoryRepository.findByActiveTrueOrderByDisplayOrderAsc().stream()
                .map(cat -> CategoryResponse.builder()
                        .id(cat.getId())
                        .name(cat.getName())
                        .slug(cat.getSlug())
                        .description(cat.getDescription())
                        .imageUrl(cat.getImageUrl())
                        .displayOrder(cat.getDisplayOrder())
                        .build()
                )
                .collect(Collectors.toList());
    }

    /**
     * Recursive mapper: Converts a Category entity and its children into CategoryResponse DTO.
     */
    private CategoryResponse mapToTreeDto(Category category) {
        List<CategoryResponse> childDtos = null;

        if (category.getSubCategories() != null && !category.getSubCategories().isEmpty()) {
            childDtos = category.getSubCategories().stream()
                    .filter(Category::isActive)
                    .map(this::mapToTreeDto) // Recursion
                    .collect(Collectors.toList());
        }

        return CategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .slug(category.getSlug())
                .description(category.getDescription())
                .imageUrl(category.getImageUrl())
                .displayOrder(category.getDisplayOrder())
                .subCategories(childDtos)
                .build();
    }
}