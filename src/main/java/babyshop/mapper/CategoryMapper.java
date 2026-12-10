package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.dto.category.CategoryResponse;
import babyshop.entity.Category;

@Component
public class CategoryMapper {

    public CategoryResponse toResponse(Category category) {

        return new CategoryResponse(

                category.getId(),
                category.getName(),
                category.getSlug(),
                category.getDescription(),
                category.getSeoTitle(),
                category.getSeoDescription(),
                category.getImageUrl(),

                category.getParent() == null
                    ? null
                    : category.getParent().getId(),

                category.isActive(),
                category.getSortOrder(),
                category.getCreatedAt(),
                category.getUpdatedAt()
        );
    }
}