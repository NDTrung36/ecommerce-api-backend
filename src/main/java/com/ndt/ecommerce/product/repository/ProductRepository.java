package com.ndt.ecommerce.product.repository;

import com.ndt.ecommerce.product.entity.Product;
import com.ndt.ecommerce.product.enums.ProductStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsBySku(String sku);

    boolean existsBySlug(String slug);

    boolean existsByCategoryIdAndStatusNot(Long categoryId, ProductStatus status);
}
