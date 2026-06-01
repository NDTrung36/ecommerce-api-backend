package com.ndt.ecommerce.cart.service;

import com.ndt.ecommerce.cart.dto.request.AddCartItemRequest;
import com.ndt.ecommerce.cart.dto.request.UpdateCartItemRequest;
import com.ndt.ecommerce.cart.dto.response.CartItemResponse;
import com.ndt.ecommerce.cart.dto.response.CartResponse;
import com.ndt.ecommerce.cart.entity.Cart;
import com.ndt.ecommerce.cart.entity.CartItem;
import com.ndt.ecommerce.cart.repository.CartItemRepository;
import com.ndt.ecommerce.cart.repository.CartRepository;
import com.ndt.ecommerce.common.exception.BadRequestException;
import com.ndt.ecommerce.common.exception.ResourceNotFoundException;
import com.ndt.ecommerce.product.entity.Product;
import com.ndt.ecommerce.product.enums.ProductStatus;
import com.ndt.ecommerce.product.repository.ProductRepository;
import com.ndt.ecommerce.security.SecurityUtils;
import com.ndt.ecommerce.user.entity.User;
import com.ndt.ecommerce.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    /**
     * Get the current user's cart.
     * Creates a new cart if the user doesn't have one yet.
     */
    @Transactional
    public CartResponse getMyCart() {
        Cart cart = getOrCreateCart();
        return buildCartResponse(cart);
    }

    /**
     * Add a product to the current user's cart.
     * If the product already exists in the cart, quantity is accumulated.
     */
    @Transactional
    public CartResponse addItem(AddCartItemRequest request) {
        Cart cart = getOrCreateCart();

        // Find product
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        // Validate product status
        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new BadRequestException("Product is not available");
        }

        // Validate stock
        if (product.getStockQuantity() <= 0) {
            throw new BadRequestException("Product is out of stock");
        }

        // Check if product already in cart
        var existingItem = cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId());

        if (existingItem.isPresent()) {
            // Accumulate quantity
            CartItem cartItem = existingItem.get();
            int newQuantity = cartItem.getQuantity() + request.getQuantity();

            if (newQuantity > product.getStockQuantity()) {
                throw new BadRequestException("Quantity exceeds available stock");
            }

            cartItem.setQuantity(newQuantity);
            cartItemRepository.save(cartItem);
        } else {
            // Create new cart item
            if (request.getQuantity() > product.getStockQuantity()) {
                throw new BadRequestException("Quantity exceeds available stock");
            }

            CartItem cartItem = CartItem.builder()
                    .cart(cart)
                    .product(product)
                    .quantity(request.getQuantity())
                    .build();

            cartItemRepository.save(cartItem);
        }

        return buildCartResponse(cart);
    }

    /**
     * Update the quantity of a specific item in the cart.
     */
    @Transactional
    public CartResponse updateItem(Long itemId, UpdateCartItemRequest request) {
        Cart cart = getOrCreateCart();

        // Find cart item
        CartItem cartItem = cartItemRepository.findByIdAndCartId(itemId, cart.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));

        // Validate product status
        Product product = cartItem.getProduct();
        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new BadRequestException("Product is not available");
        }

        // Validate quantity against stock
        if (request.getQuantity() > product.getStockQuantity()) {
            throw new BadRequestException("Quantity exceeds available stock");
        }

        cartItem.setQuantity(request.getQuantity());
        cartItemRepository.save(cartItem);

        return buildCartResponse(cart);
    }

    /**
     * Remove a specific item from the cart.
     */
    @Transactional
    public CartResponse removeItem(Long itemId) {
        Cart cart = getOrCreateCart();

        // Find cart item
        CartItem cartItem = cartItemRepository.findByIdAndCartId(itemId, cart.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));

        cartItemRepository.delete(cartItem);

        return buildCartResponse(cart);
    }

    /**
     * Clear all items from the cart.
     */
    @Transactional
    public CartResponse clearCart() {
        Cart cart = getOrCreateCart();

        cartItemRepository.deleteByCartId(cart.getId());

        return CartResponse.builder()
                .cartId(cart.getId())
                .items(new ArrayList<>())
                .totalItems(0)
                .totalAmount(BigDecimal.ZERO)
                .build();
    }

    // ===== Private helper methods =====

    /**
     * Get existing cart or create a new one for the current user.
     */
    private Cart getOrCreateCart() {
        Long userId = SecurityUtils.getCurrentUserId();

        return cartRepository.findByUserId(userId)
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

                    Cart newCart = Cart.builder()
                            .user(user)
                            .build();

                    return cartRepository.save(newCart);
                });
    }

    /**
     * Build CartResponse from Cart entity.
     * Prices are calculated from current product prices (not stored in CartItem).
     */
    private CartResponse buildCartResponse(Cart cart) {
        List<CartItem> cartItems = cartItemRepository.findByCartId(cart.getId());

        List<CartItemResponse> itemResponses = cartItems.stream()
                .map(this::mapToCartItemResponse)
                .toList();

        int totalItems = itemResponses.stream()
                .mapToInt(CartItemResponse::getQuantity)
                .sum();

        BigDecimal totalAmount = itemResponses.stream()
                .map(CartItemResponse::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return CartResponse.builder()
                .cartId(cart.getId())
                .items(itemResponses)
                .totalItems(totalItems)
                .totalAmount(totalAmount)
                .build();
    }

    /**
     * Map a CartItem entity to CartItemResponse DTO.
     * unitPrice = salePrice if present, otherwise price.
     * subtotal = unitPrice * quantity.
     */
    private CartItemResponse mapToCartItemResponse(CartItem cartItem) {
        Product product = cartItem.getProduct();

        BigDecimal originalPrice = product.getPrice();
        BigDecimal salePrice = product.getSalePrice();
        BigDecimal unitPrice = (salePrice != null) ? salePrice : originalPrice;
        BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(cartItem.getQuantity()));

        return CartItemResponse.builder()
                .itemId(cartItem.getId())
                .productId(product.getId())
                .productName(product.getName())
                .productSlug(product.getSlug())
                .productSku(product.getSku())
                .productThumbnail(product.getThumbnailUrl())
                .originalPrice(originalPrice)
                .salePrice(salePrice)
                .unitPrice(unitPrice)
                .quantity(cartItem.getQuantity())
                .subtotal(subtotal)
                .stockQuantity(product.getStockQuantity())
                .productStatus(product.getStatus().name())
                .build();
    }
}
