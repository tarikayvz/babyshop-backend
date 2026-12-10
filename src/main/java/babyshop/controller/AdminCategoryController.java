package babyshop.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import babyshop.dto.category.CategoryRequest;
import babyshop.dto.category.CategoryResponse;
import babyshop.service.CategoryService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/categories")
@RequiredArgsConstructor
public class AdminCategoryController {

    private final CategoryService categoryService;

    @PostMapping
    public ResponseEntity<CategoryResponse> create(
            @Valid @RequestBody CategoryRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(categoryService.create(request));
    }

    @GetMapping
    public List<CategoryResponse> getAll() {

        return categoryService.getAll();
    }

    @PutMapping("/{id}")
    public CategoryResponse update(
            @PathVariable Long id,
            @Valid @RequestBody CategoryRequest request) {

        return categoryService.update(id, request);
    }

    @PatchMapping("/{id}/activate")
    public CategoryResponse activate(
            @PathVariable Long id) {

        return categoryService.changeStatus(id, true);
    }

    @PatchMapping("/{id}/deactivate")
    public CategoryResponse deactivate(
            @PathVariable Long id) {

        return categoryService.changeStatus(id, false);
    }
}