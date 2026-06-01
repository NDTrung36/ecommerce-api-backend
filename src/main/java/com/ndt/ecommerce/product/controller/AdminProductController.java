package com.ndt.ecommerce.product.controller;

import com.ndt.ecommerce.common.response.ApiResponse;
import com.ndt.ecommerce.common.response.PageResponse;
import com.ndt.ecommerce.product.dto.request.CreateProductRequest;
import com.ndt.ecommerce.product.dto.request.UpdateProductRequest;
import com.ndt.ecommerce.product.dto.request.UpdateProductStatusRequest;
import com.ndt.ecommerce.product.dto.response.ProductResponse;
import com.ndt.ecommerce.product.enums.ProductStatus;
import com.ndt.ecommerce.product.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/admin/products")
@RequiredArgsConstructor
@Tag(name = "Admin Product", description = "Admin Product APIs")
@SecurityRequirement(name = "bearerAuth")
public class AdminProductController {

    private final ProductService productService;

    @GetMapping
    @Operation(
            summary = "Get admin products",
            description = "Search and filter all products by keyword, category, status, price range, pagination, and sorting."
    )
    public ApiResponse<PageResponse<ProductResponse>> getProducts(
            @Parameter(description = "Search by product name or SKU")
            @RequestParam(required = false) String keyword,
            @Parameter(description = "Filter by category id")
            @RequestParam(required = false) Long categoryId,
            @Parameter(description = "Filter by product status")
            @RequestParam(required = false) ProductStatus status,
            @Parameter(description = "Minimum price")
            @RequestParam(required = false) BigDecimal minPrice,
            @Parameter(description = "Maximum price")
            @RequestParam(required = false) BigDecimal maxPrice,
            @Parameter(description = "Page index, defaults to 0 when negative")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size, clamped to 1..100 with default 10")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Sort field: name, price, createdAt, updatedAt, stockQuantity")
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @Parameter(description = "Sort direction: asc or desc")
            @RequestParam(defaultValue = "desc") String sortDirection) {

        PageResponse<ProductResponse> response = productService.getAdminProducts(
                keyword,
                categoryId,
                status,
                minPrice,
                maxPrice,
                page,
                size,
                sortBy,
                sortDirection
        );
        return ApiResponse.success("Get admin products successfully", response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get admin product by id")
    public ApiResponse<ProductResponse> getProductById(@PathVariable Long id) {
        ProductResponse response = productService.getAdminProductById(id);
        return ApiResponse.success("Get admin product successfully", response);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create product")
    public ApiResponse<ProductResponse> createProduct(@Valid @RequestBody CreateProductRequest request) {
        ProductResponse response = productService.createProduct(request);
        return ApiResponse.success("Create product successfully", response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update product")
    public ApiResponse<ProductResponse> updateProduct(@PathVariable Long id, @Valid @RequestBody UpdateProductRequest request) {
        ProductResponse response = productService.updateProduct(id, request);
        return ApiResponse.success("Update product successfully", response);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update product status")
    public ApiResponse<ProductResponse> updateProductStatus(@PathVariable Long id, @Valid @RequestBody UpdateProductStatusRequest request) {
        ProductResponse response = productService.updateProductStatus(id, request);
        return ApiResponse.success("Update product status successfully", response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete product")
    public ApiResponse<Void> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ApiResponse.success("Delete product successfully");
    }
}
