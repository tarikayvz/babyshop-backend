package babyshop.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.category.CategoryRequest;
import babyshop.dto.category.CategoryResponse;

import babyshop.entity.Category;
import babyshop.exception.ApiException;
import babyshop.mapper.CategoryMapper;
import babyshop.repository.CategoryRepository;
import babyshop.util.SlugUtils;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    // ==========================================
    // CREATE
    // ==========================================

    @Transactional
    public CategoryResponse create(CategoryRequest request) {

        String slug = generateSlug(request.name());

        if (categoryRepository.existsBySlug(slug)) {

            throw duplicateCategory();
        }

        Category category = new Category();

        category.setName(request.name().trim());
        category.setSeoTitle(request.seoTitle() == null || request.seoTitle().isBlank() ? null : request.seoTitle().trim());
        category.setSeoDescription(request.seoDescription() == null || request.seoDescription().isBlank() ? null : request.seoDescription().trim());
        category.setSlug(slug);
        category.setDescription(request.description());
        category.setImageUrl(request.imageUrl());
        category.setSortOrder(request.sortOrder());
        category.setActive(true);

        category.setParent(
                resolveParent(request.parentId(), null)
        );

        return categoryMapper.toResponse(
                categoryRepository.save(category)
        );
    }

    // ==========================================
    // UPDATE
    // ==========================================

    @Transactional
    public CategoryResponse update(
            Long id,
            CategoryRequest request) {

        Category category = findCategory(id);

        String slug = generateSlug(request.name());

        if (categoryRepository.existsBySlugAndIdNot(
                slug, id)) {

            throw duplicateCategory();
        }

        category.setParent(
                resolveParent(request.parentId(), id)
        );

        category.setName(request.name().trim());
        category.setSeoTitle(request.seoTitle() == null || request.seoTitle().isBlank() ? null : request.seoTitle().trim());
        category.setSeoDescription(request.seoDescription() == null || request.seoDescription().isBlank() ? null : request.seoDescription().trim());
        category.setSlug(slug);
        category.setDescription(request.description());
        category.setImageUrl(request.imageUrl());
        category.setSortOrder(request.sortOrder());

        return categoryMapper.toResponse(
                categoryRepository.saveAndFlush(category)
        );
    }

    // ==========================================
    // ADMIN LIST
    // ==========================================

    @Transactional(readOnly = true)
    public List<CategoryResponse> getAll() {

        return categoryRepository
                .findAllByOrderBySortOrderAscNameAsc()
                .stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    // ==========================================
    // PUBLIC LIST
    // ==========================================

    @Transactional(readOnly = true)
    public List<CategoryResponse> getActiveCategories() {

        return categoryRepository
                .findByActiveTrueOrderBySortOrderAscNameAsc()
                .stream()
                .filter(this::isEffectivelyActive)
                .map(categoryMapper::toResponse)
                .toList();
    }

    // ==========================================
    // GET BY SLUG
    // ==========================================

    @Transactional(readOnly = true)
    public CategoryResponse getBySlug(String slug) {

        Category category = categoryRepository
                .findBySlug(slug)
                .orElseThrow(this::categoryNotFound);

        if (!isEffectivelyActive(category)) {

            throw categoryNotFound();
        }

        return categoryMapper.toResponse(category);
    }

    // ==========================================
    // ACTIVATE / DEACTIVATE
    // ==========================================

    @Transactional
    public CategoryResponse changeStatus(
            Long id,
            boolean active) {

        Category category = findCategory(id);

        category.setActive(active);

        return categoryMapper.toResponse(
                categoryRepository.saveAndFlush(category)
        );
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private Category findCategory(Long id) {

        return categoryRepository.findById(id)
                .orElseThrow(this::categoryNotFound);
    }

    private Category resolveParent(
            Long parentId,
            Long categoryId) {

        if (parentId == null) {

            return null;
        }

        Category parent = findCategory(parentId);

        Category current = parent;

        while (current != null) {

            if (current.getId().equals(categoryId)) {

                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "INVALID_CATEGORY_PARENT",
                        "Kategori kendi alt kategorisine bağlanamaz."
                );
            }

            current = current.getParent();
        }

        return parent;
    }

    private boolean isEffectivelyActive(Category category) {

        Category current = category;

        while (current != null) {

            if (!current.isActive()) {

                return false;
            }

            current = current.getParent();
        }

        return true;
    }

    private String generateSlug(String name) {

        String slug = SlugUtils.generate(name);

        if (slug.isBlank() || slug.length() > 150) {

            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_CATEGORY_NAME",
                    "Geçersiz kategori adı."
            );
        }

        return slug;
    }

    private ApiException categoryNotFound() {

        return new ApiException(
                HttpStatus.NOT_FOUND,
                "CATEGORY_NOT_FOUND",
                "Kategori bulunamadı."
        );
    }

    private ApiException duplicateCategory() {

        return new ApiException(
                HttpStatus.CONFLICT,
                "CATEGORY_ALREADY_EXISTS",
                "Bu kategori zaten mevcut."
        );
    }
}