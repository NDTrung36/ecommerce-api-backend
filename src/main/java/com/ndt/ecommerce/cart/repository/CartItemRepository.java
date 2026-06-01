package com.ndt.ecommerce.cart.repository;

import com.ndt.ecommerce.cart.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    Optional<CartItem> findByCartIdAndProductId(Long cartId, Long productId);

    Optional<CartItem> findByIdAndCartId(Long itemId, Long cartId);

    List<CartItem> findByCartId(Long cartId);

    void deleteByCartId(Long cartId);

    boolean existsByIdAndCartId(Long itemId, Long cartId);
}
