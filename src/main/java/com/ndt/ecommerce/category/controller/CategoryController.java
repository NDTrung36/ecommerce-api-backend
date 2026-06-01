package com.ndt.ecommerce.category.controller;

import com.ndt.ecommerce.category.dto.response.CategoryResponse;
import com.ndt.ecommerce.category.service.CategoryService;
import com.ndt.ecommerce.common.response.ApiResponse;
import com.ndt.ecommerce.common.response.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
@Tag(name = "Public Category", description = "Public Category APIs")
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    @Operation(summary = "Get public categories")
    public ApiResponse<PageResponse<CategoryResponse>> getCategories(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDirection) {

        PageResponse<CategoryResponse> response = categoryService.getPublicCategories(keyword, page, size, sortBy, sortDirection);
        return ApiResponse.success("Get categories successfully", response);
    }

    @GetMapping("/{slug}")
    @Operation(summary = "Get public category by slug")
    public ApiResponse<CategoryResponse> getCategoryBySlug(@PathVariable String slug) {
        CategoryResponse response = categoryService.getPublicCategoryBySlug(slug);
        return ApiResponse.success("Get category successfully", response);
    }
}
