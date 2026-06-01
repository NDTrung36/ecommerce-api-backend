package com.ndt.ecommerce.product.service;

import com.ndt.ecommerce.category.entity.Category;
import com.ndt.ecommerce.category.enums.CategoryStatus;
import com.ndt.ecommerce.category.repository.CategoryRepository;
import com.ndt.ecommerce.common.exception.BadRequestException;
import com.ndt.ecommerce.common.exception.ConflictException;
import com.ndt.ecommerce.common.exception.ResourceNotFoundException;
import com.ndt.ecommerce.common.response.PageResponse;
import com.ndt.ecommerce.common.util.SlugUtil;
import com.ndt.ecommerce.product.dto.request.CreateProductRequest;
import com.ndt.ecommerce.product.dto.request.UpdateProductRequest;
import com.ndt.ecommerce.product.dto.request.UpdateProductStatusRequest;
import com.ndt.ecommerce.product.dto.response.ProductResponse;
import com.ndt.ecommerce.product.entity.Product;
import com.ndt.ecommerce.product.enums.ProductStatus;
import com.ndt.ecommerce.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> getPublicProducts(int page, int size, String sortBy, String sortDirection) {
        Pageable pageable = createPageable(page, size, sortBy, sortDirection);

        Page<Product> productPage = productRepository.findByStatus(ProductStatus.ACTIVE, pageable);
        Page<ProductResponse> responsePage = productPage.map(this::mapToProductResponse);

        return PageResponse.of(responsePage);
    }

    @Transactional(readOnly = true)
    public ProductResponse getPublicProductBySlug(String slug) {
        Product product = productRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with slug: " + slug));

        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new ResourceNotFoundException("Product not found with slug: " + slug);
        }

        return mapToProductResponse(product);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> getAdminProducts(ProductStatus status, int page, int size, String sortBy, String sortDirection) {
        Pageable pageable = createPageable(page, size, sortBy, sortDirection);

        Page<Product> productPage = status == null
                ? productRepository.findAll(pageable)
                : productRepository.findByStatus(status, pageable);
        Page<ProductResponse> responsePage = productPage.map(this::mapToProductResponse);

        return PageResponse.of(responsePage);
    }

    @Transactional(readOnly = true)
    public ProductResponse getAdminProductById(Long id) {
        Product product = getProductById(id);
        return mapToProductResponse(product);
    }

    @Transactional
    public ProductResponse createProduct(CreateProductRequest request) {
        validateSalePrice(request.getPrice(), request.getSalePrice());

        Category category = getActiveCategory(request.getCategoryId());
        String slug = generateSlug(request.getName());

        if (productRepository.existsBySlug(slug)) {
            throw new ConflictException("Product already exists with name: " + request.getName());
        }

        if (productRepository.existsBySku(request.getSku())) {
            throw new ConflictException("SKU already exists: " + request.getSku());
        }

        Product product = Product.builder()
                .name(request.getName())
                .slug(slug)
                .description(request.getDescription())
                .sku(request.getSku())
                .price(request.getPrice())
                .salePrice(request.getSalePrice())
                .stockQuantity(request.getStockQuantity())
                .thumbnailUrl(request.getThumbnailUrl())
                .category(category)
                .status(resolveInitialStatus(request.getStockQuantity()))
                .build();

        product = productRepository.save(product);
        log.info("Product created with id: {}", product.getId());

        return mapToProductResponse(product);
    }

    @Transactional
    public ProductResponse updateProduct(Long id, UpdateProductRequest request) {
        Product product = getProductById(id);
        validateProductCanBeUpdated(product);
        validateSalePrice(request.getPrice(), request.getSalePrice());

        Category category = getActiveCategory(request.getCategoryId());
        String newSlug = generateSlug(request.getName());

        if (productRepository.existsBySlugAndIdNot(newSlug, id)) {
            throw new ConflictException("Product already exists with name: " + request.getName());
        }

        if (productRepository.existsBySkuAndIdNot(request.getSku(), id)) {
            throw new ConflictException("SKU already exists: " + request.getSku());
        }

        product.setName(request.getName());
        product.setSlug(newSlug);
        product.setDescription(request.getDescription());
        product.setSku(request.getSku());
        product.setPrice(request.getPrice());
        product.setSalePrice(request.getSalePrice());
        product.setStockQuantity(request.getStockQuantity());
        product.setThumbnailUrl(request.getThumbnailUrl());
        product.setCategory(category);

        if (request.getStockQuantity() == 0) {
            product.setStatus(ProductStatus.OUT_OF_STOCK);
        }

        product = productRepository.save(product);
        log.info("Product updated with id: {}", product.getId());

        return mapToProductResponse(product);
    }

    @Transactional
    public ProductResponse updateProductStatus(Long id, UpdateProductStatusRequest request) {
        Product product = getProductById(id);
        validateProductCanBeUpdated(product);

        ProductStatus newStatus = request.getStatus();
        if (newStatus == null || newStatus == ProductStatus.DELETED) {
            throw new BadRequestException("Invalid product status");
        }

        if (newStatus == ProductStatus.ACTIVE && product.getStockQuantity() == 0) {
            throw new BadRequestException("Cannot activate product with zero stock");
        }

        product.setStatus(newStatus);
        product = productRepository.save(product);
        log.info("Product status updated with id: {}", product.getId());

        return mapToProductResponse(product);
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = getProductById(id);

        if (product.getStatus() == ProductStatus.DELETED) {
            return;
        }

        long deletedSuffix = System.currentTimeMillis();
        product.setStatus(ProductStatus.DELETED);
        product.setDeletedAt(LocalDateTime.now());
        product.setSlug(product.getSlug() + "*deleted*" + deletedSuffix);
        product.setSku(product.getSku() + "*deleted*" + deletedSuffix);

        productRepository.save(product);
        log.info("Product soft deleted with id: {}", product.getId());
    }

    private Pageable createPageable(int page, int size, String sortBy, String sortDirection) {
        Sort sort = sortDirection.equalsIgnoreCase(Sort.Direction.ASC.name())
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        return PageRequest.of(page, size, sort);
    }

    private Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    private Category getActiveCategory(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + categoryId));

        if (category.getStatus() != CategoryStatus.ACTIVE) {
            throw new BadRequestException("Category is not active");
        }

        return category;
    }

    private void validateProductCanBeUpdated(Product product) {
        if (product.getStatus() == ProductStatus.DELETED) {
            throw new BadRequestException("Cannot update deleted product");
        }
    }

    private void validateSalePrice(BigDecimal price, BigDecimal salePrice) {
        if (salePrice == null) {
            return;
        }

        if (salePrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Invalid sale price");
        }

        if (price != null && salePrice.compareTo(price) > 0) {
            throw new BadRequestException("Sale price must be less than or equal to price");
        }
    }

    private ProductStatus resolveInitialStatus(Integer stockQuantity) {
        return stockQuantity == 0 ? ProductStatus.OUT_OF_STOCK : ProductStatus.ACTIVE;
    }

    private String generateSlug(String name) {
        String slug = SlugUtil.toSlug(name);
        if (slug.isBlank()) {
            throw new BadRequestException("Invalid product name");
        }
        return slug;
    }

    private ProductResponse mapToProductResponse(Product product) {
        Category category = product.getCategory();

        return ProductResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .slug(product.getSlug())
                .description(product.getDescription())
                .sku(product.getSku())
                .price(product.getPrice())
                .salePrice(product.getSalePrice())
                .stockQuantity(product.getStockQuantity())
                .thumbnailUrl(product.getThumbnailUrl())
                .status(product.getStatus().name())
                .categoryId(category.getId())
                .categoryName(category.getName())
                .categorySlug(category.getSlug())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();
    }
}
