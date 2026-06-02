package com.ndt.ecommerce.product.service;

import com.ndt.ecommerce.category.entity.Category;
import com.ndt.ecommerce.category.enums.CategoryStatus;
import com.ndt.ecommerce.category.repository.CategoryRepository;
import com.ndt.ecommerce.common.exception.BadRequestException;
import com.ndt.ecommerce.common.exception.ConflictException;
import com.ndt.ecommerce.product.dto.request.CreateProductRequest;
import com.ndt.ecommerce.product.dto.request.UpdateProductStatusRequest;
import com.ndt.ecommerce.product.dto.response.ProductResponse;
import com.ndt.ecommerce.product.entity.Product;
import com.ndt.ecommerce.product.enums.ProductStatus;
import com.ndt.ecommerce.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private ProductService productService;

    private CreateProductRequest createProductRequest;
    private Category testCategory;
    private Product testProduct;

    @BeforeEach
    void setUp() {
        createProductRequest = new CreateProductRequest();
        createProductRequest.setName("Test Product");
        createProductRequest.setSku("SKU123");
        createProductRequest.setPrice(BigDecimal.valueOf(100));
        createProductRequest.setSalePrice(BigDecimal.valueOf(90));
        createProductRequest.setStockQuantity(10);
        createProductRequest.setCategoryId(1L);

        testCategory = new Category();
        testCategory.setId(1L);
        testCategory.setStatus(CategoryStatus.ACTIVE);

        testProduct = Product.builder()
                .name("Test Product")
                .sku("SKU123")
                .price(BigDecimal.valueOf(100))
                .salePrice(BigDecimal.valueOf(90))
                .stockQuantity(10)
                .category(testCategory)
                .status(ProductStatus.ACTIVE)
                .build();
        testProduct.setId(1L);
    }

    @Test
    void createProduct_success_shouldCreateActiveProduct() {
        when(categoryRepository.findById(anyLong())).thenReturn(Optional.of(testCategory));
        when(productRepository.existsBySku(anyString())).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenReturn(testProduct);

        ProductResponse response = productService.createProduct(createProductRequest);

        assertThat(response).isNotNull();
        assertThat(response.getSku()).isEqualTo("SKU123");
        assertThat(response.getStatus()).isEqualTo(ProductStatus.ACTIVE.name());
    }

    @Test
    void createProduct_inactiveCategory_shouldThrowBadRequestException() {
        testCategory.setStatus(CategoryStatus.INACTIVE);
        when(categoryRepository.findById(anyLong())).thenReturn(Optional.of(testCategory));

        assertThrows(BadRequestException.class, () -> productService.createProduct(createProductRequest));
    }

    @Test
    void createProduct_duplicateSku_shouldThrowConflictException() {
        when(categoryRepository.findById(anyLong())).thenReturn(Optional.of(testCategory));
        when(productRepository.existsBySku(anyString())).thenReturn(true);

        assertThrows(ConflictException.class, () -> productService.createProduct(createProductRequest));
    }

    @Test
    void createProduct_salePriceGreaterThanPrice_shouldThrowBadRequestException() {
        createProductRequest.setSalePrice(BigDecimal.valueOf(110));

        assertThrows(BadRequestException.class, () -> productService.createProduct(createProductRequest));
    }

    @Test
    void updateProductStatus_activeWithZeroStock_shouldThrowBadRequestException() {
        testProduct.setStockQuantity(0);
        when(productRepository.findById(anyLong())).thenReturn(Optional.of(testProduct));

        UpdateProductStatusRequest request = new UpdateProductStatusRequest();
        request.setStatus(ProductStatus.ACTIVE);
        assertThrows(BadRequestException.class, () -> productService.updateProductStatus(1L, request));
    }
}
