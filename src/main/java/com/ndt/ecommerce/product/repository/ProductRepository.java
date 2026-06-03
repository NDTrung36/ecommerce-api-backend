package com.ndt.ecommerce.product.repository;

import com.ndt.ecommerce.product.entity.Product;
import com.ndt.ecommerce.product.enums.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    Optional<Product> findBySlug(String slug);

    boolean existsBySku(String sku);

    boolean existsBySlug(String slug);

    boolean existsBySkuAndIdNot(String sku, Long id);

    boolean existsBySlugAndIdNot(String slug, Long id);

    Page<Product> findByStatus(ProductStatus status, Pageable pageable);

    boolean existsByCategoryIdAndStatusNot(Long categoryId, ProductStatus status);

    /**
     * Atomically decrease stock quantity for a product.
     * Only succeeds if product is ACTIVE and has enough stock.
     *
     * @return 1 if successful, 0 if insufficient stock or product not active
     */
    @Modifying
    @Query("""
            UPDATE Product p
            SET p.stockQuantity = p.stockQuantity - :quantity
            WHERE p.id = :productId
            AND p.stockQuantity >= :quantity
            AND p.status = :status
            """)
    int decreaseStock(@Param("productId") Long productId,
                      @Param("quantity") Integer quantity,
                      @Param("status") ProductStatus status);

    /**
     * Atomically mark product as OUT_OF_STOCK if stock reaches zero.
     */
    @Modifying
    @Query("""
            UPDATE Product p
            SET p.status = com.ndt.ecommerce.product.enums.ProductStatus.OUT_OF_STOCK
            WHERE p.id = :productId
            AND p.stockQuantity = 0
            AND p.status = com.ndt.ecommerce.product.enums.ProductStatus.ACTIVE
            """)
    int markOutOfStockIfZero(@Param("productId") Long productId);

    /**
     * Atomically increase stock quantity for a product (used for order cancellation).
     *
     * @return 1 if successful
     */
    @Modifying
    @Query("""
            UPDATE Product p
            SET p.stockQuantity = p.stockQuantity + :quantity
            WHERE p.id = :productId
            """)
    int increaseStock(@Param("productId") Long productId,
                      @Param("quantity") Integer quantity);
}
