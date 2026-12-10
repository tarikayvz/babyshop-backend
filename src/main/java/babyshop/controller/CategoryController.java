package babyshop.controller;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.category.CategoryResponse;
import babyshop.service.CategoryService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public List<CategoryResponse> getCategories() {

        return categoryService.getActiveCategories();
    }

    @GetMapping("/{slug}")
    public CategoryResponse getCategory(
            @PathVariable String slug) {

        return categoryService.getBySlug(slug);
    }
}