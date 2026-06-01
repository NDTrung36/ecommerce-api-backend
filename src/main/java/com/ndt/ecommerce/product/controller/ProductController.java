package com.ndt.ecommerce.product.controller;

import com.ndt.ecommerce.common.response.ApiResponse;
import com.ndt.ecommerce.common.response.PageResponse;
import com.ndt.ecommerce.product.dto.response.ProductResponse;
import com.ndt.ecommerce.product.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@Tag(name = "Public Product", description = "Public Product APIs")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    @Operation(
            summary = "Get public products",
            description = "Search and filter ACTIVE products by keyword, category, price range, pagination, and sorting."
    )
    public ApiResponse<PageResponse<ProductResponse>> getProducts(
            @Parameter(description = "Search by product name or SKU")
            @RequestParam(required = false) String keyword,
            @Parameter(description = "Filter by category id")
            @RequestParam(required = false) Long categoryId,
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

        PageResponse<ProductResponse> response = productService.getPublicProducts(
                keyword,
                categoryId,
                minPrice,
                maxPrice,
                page,
                size,
                sortBy,
                sortDirection
        );
        return ApiResponse.success("Get products successfully", response);
    }

    @GetMapping("/{slug}")
    @Operation(summary = "Get public product by slug")
    public ApiResponse<ProductResponse> getProductBySlug(@PathVariable String slug) {
        ProductResponse response = productService.getPublicProductBySlug(slug);
        return ApiResponse.success("Get product successfully", response);
    }
}
