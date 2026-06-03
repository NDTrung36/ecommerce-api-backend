package com.ndt.ecommerce.category.service;

import com.ndt.ecommerce.category.dto.request.CreateCategoryRequest;
import com.ndt.ecommerce.category.dto.request.UpdateCategoryRequest;
import com.ndt.ecommerce.category.dto.request.UpdateCategoryStatusRequest;
import com.ndt.ecommerce.category.dto.response.CategoryResponse;
import com.ndt.ecommerce.category.entity.Category;
import com.ndt.ecommerce.category.enums.CategoryStatus;
import com.ndt.ecommerce.category.repository.CategoryRepository;
import com.ndt.ecommerce.common.exception.BadRequestException;
import com.ndt.ecommerce.common.exception.ConflictException;
import com.ndt.ecommerce.common.exception.ResourceNotFoundException;
import com.ndt.ecommerce.common.response.PageResponse;
import com.ndt.ecommerce.common.util.SlugUtil;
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

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class CategoryService {

    private static final java.util.Set<String> ALLOWED_SORT_FIELDS = java.util.Set.of(
            "id", "name", "slug", "status", "createdAt", "updatedAt"
    );

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public PageResponse<CategoryResponse> getPublicCategories(String keyword, int page, int size, String sortBy, String sortDirection) {
        String finalSortBy = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
        Sort sort = sortDirection.equalsIgnoreCase(Sort.Direction.ASC.name()) ? Sort.by(finalSortBy).ascending() : Sort.by(finalSortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Category> categoryPage = categoryRepository.findAllByStatusAndKeyword(CategoryStatus.ACTIVE, keyword, pageable);
        Page<CategoryResponse> responsePage = categoryPage.map(this::mapToCategoryResponse);

        return PageResponse.of(responsePage);
    }

    @Transactional(readOnly = true)
    public CategoryResponse getPublicCategoryBySlug(String slug) {
        Category category = categoryRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with slug: " + slug));

        if (category.getStatus() != CategoryStatus.ACTIVE) {
            throw new ResourceNotFoundException("Category not found with slug: " + slug);
        }

        return mapToCategoryResponse(category);
    }

    @Transactional(readOnly = true)
    public PageResponse<CategoryResponse> getAdminCategories(String keyword, CategoryStatus status, int page, int size, String sortBy, String sortDirection) {
        String finalSortBy = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
        Sort sort = sortDirection.equalsIgnoreCase(Sort.Direction.ASC.name()) ? Sort.by(finalSortBy).ascending() : Sort.by(finalSortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Category> categoryPage = categoryRepository.findAllByStatusAndKeyword(status, keyword, pageable);
        Page<CategoryResponse> responsePage = categoryPage.map(this::mapToCategoryResponse);

        return PageResponse.of(responsePage);
    }

    @Transactional(readOnly = true)
    public CategoryResponse getAdminCategoryById(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));

        return mapToCategoryResponse(category);
    }

    @Transactional
    public CategoryResponse createCategory(CreateCategoryRequest request) {
        String slug = SlugUtil.toSlug(request.getName());

        if (categoryRepository.existsBySlug(slug)) {
            throw new ConflictException("Category already exists with name: " + request.getName());
        }

        Category category = Category.builder()
                .name(request.getName())
                .slug(slug)
                .description(request.getDescription())
                .status(CategoryStatus.ACTIVE)
                .build();

        category = categoryRepository.save(category);
        log.info("Category created with id: {}", category.getId());

        return mapToCategoryResponse(category);
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, UpdateCategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));

        if (category.getStatus() == CategoryStatus.DELETED) {
            throw new BadRequestException("Cannot update deleted category");
        }

        String newSlug = SlugUtil.toSlug(request.getName());

        if (categoryRepository.existsBySlugAndIdNot(newSlug, id)) {
            throw new ConflictException("Category already exists with name: " + request.getName());
        }

        category.setName(request.getName());
        category.setSlug(newSlug);
        category.setDescription(request.getDescription());

        category = categoryRepository.save(category);
        log.info("Category updated with id: {}", category.getId());

        return mapToCategoryResponse(category);
    }

    @Transactional
    public CategoryResponse updateCategoryStatus(Long id, UpdateCategoryStatusRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));

        if (category.getStatus() == CategoryStatus.DELETED) {
            throw new BadRequestException("Cannot update status of a deleted category");
        }

        if (request.getStatus() == CategoryStatus.DELETED) {
            throw new BadRequestException("Cannot update status to DELETED. Use delete API instead.");
        }

        category.setStatus(request.getStatus());

        category = categoryRepository.save(category);
        log.info("Category status updated with id: {}", category.getId());

        return mapToCategoryResponse(category);
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));

        if (category.getStatus() == CategoryStatus.DELETED) {
            return; // Already deleted
        }

        if (productRepository.existsByCategoryIdAndStatusNot(id, ProductStatus.DELETED)) {
            throw new ConflictException("Cannot delete category because it still contains products");
        }

        category.setStatus(CategoryStatus.DELETED);
        category.setDeletedAt(LocalDateTime.now());
        category.setSlug(category.getSlug() + "-deleted-" + System.currentTimeMillis());

        categoryRepository.save(category);
        log.info("Category soft deleted with id: {}", category.getId());
    }

    private CategoryResponse mapToCategoryResponse(Category category) {
        return CategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .slug(category.getSlug())
                .description(category.getDescription())
                .status(category.getStatus().name())
                .createdAt(category.getCreatedAt())
                .updatedAt(category.getUpdatedAt())
                .build();
    }
}
