package com.ndt.ecommerce.category.controller;

import com.ndt.ecommerce.category.dto.request.CreateCategoryRequest;
import com.ndt.ecommerce.category.dto.request.UpdateCategoryRequest;
import com.ndt.ecommerce.category.dto.request.UpdateCategoryStatusRequest;
import com.ndt.ecommerce.category.dto.response.CategoryResponse;
import com.ndt.ecommerce.category.enums.CategoryStatus;
import com.ndt.ecommerce.category.service.CategoryService;
import com.ndt.ecommerce.common.response.ApiResponse;
import com.ndt.ecommerce.common.response.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/categories")
@RequiredArgsConstructor
@Tag(name = "Admin Category", description = "Admin Category APIs")
@SecurityRequirement(name = "bearerAuth")
public class AdminCategoryController {

    private final CategoryService categoryService;

    @GetMapping
    @Operation(summary = "Get admin categories")
    public ApiResponse<PageResponse<CategoryResponse>> getCategories(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) CategoryStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDirection) {

        PageResponse<CategoryResponse> response = categoryService.getAdminCategories(keyword, status, page, size, sortBy, sortDirection);
        return ApiResponse.success("Get admin categories successfully", response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get admin category by id")
    public ApiResponse<CategoryResponse> getCategoryById(@PathVariable Long id) {
        CategoryResponse response = categoryService.getAdminCategoryById(id);
        return ApiResponse.success("Get admin category successfully", response);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create category")
    public ApiResponse<CategoryResponse> createCategory(@Valid @RequestBody CreateCategoryRequest request) {
        CategoryResponse response = categoryService.createCategory(request);
        return ApiResponse.success("Create category successfully", response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update category")
    public ApiResponse<CategoryResponse> updateCategory(@PathVariable Long id, @Valid @RequestBody UpdateCategoryRequest request) {
        CategoryResponse response = categoryService.updateCategory(id, request);
        return ApiResponse.success("Update category successfully", response);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update category status")
    public ApiResponse<CategoryResponse> updateCategoryStatus(@PathVariable Long id, @Valid @RequestBody UpdateCategoryStatusRequest request) {
        CategoryResponse response = categoryService.updateCategoryStatus(id, request);
        return ApiResponse.success("Update category status successfully", response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete category")
    public ApiResponse<Void> deleteCategory(@PathVariable Long id) {
        categoryService.deleteCategory(id);
        return ApiResponse.success("Delete category successfully");
    }
}
