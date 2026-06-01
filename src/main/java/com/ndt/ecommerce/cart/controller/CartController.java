package com.ndt.ecommerce.cart.controller;

import com.ndt.ecommerce.cart.dto.request.AddCartItemRequest;
import com.ndt.ecommerce.cart.dto.request.UpdateCartItemRequest;
import com.ndt.ecommerce.cart.dto.response.CartResponse;
import com.ndt.ecommerce.cart.service.CartService;
import com.ndt.ecommerce.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cart")
@RequiredArgsConstructor
@Tag(name = "Cart", description = "Cart Management APIs")
@SecurityRequirement(name = "bearerAuth")
public class CartController {

    private final CartService cartService;

    @GetMapping
    @Operation(summary = "Get current user's cart")
    public ApiResponse<CartResponse> getMyCart() {
        CartResponse response = cartService.getMyCart();
        return ApiResponse.success("Get cart successfully", response);
    }

    @PostMapping("/items")
    @Operation(summary = "Add item to cart")
    public ApiResponse<CartResponse> addItem(@Valid @RequestBody AddCartItemRequest request) {
        CartResponse response = cartService.addItem(request);
        return ApiResponse.success("Add item to cart successfully", response);
    }

    @PutMapping("/items/{itemId}")
    @Operation(summary = "Update cart item quantity")
    public ApiResponse<CartResponse> updateItem(
            @PathVariable Long itemId,
            @Valid @RequestBody UpdateCartItemRequest request) {
        CartResponse response = cartService.updateItem(itemId, request);
        return ApiResponse.success("Update cart item successfully", response);
    }

    @DeleteMapping("/items/{itemId}")
    @Operation(summary = "Remove item from cart")
    public ApiResponse<CartResponse> removeItem(@PathVariable Long itemId) {
        CartResponse response = cartService.removeItem(itemId);
        return ApiResponse.success("Remove cart item successfully", response);
    }

    @DeleteMapping
    @Operation(summary = "Clear all items from cart")
    public ApiResponse<CartResponse> clearCart() {
        CartResponse response = cartService.clearCart();
        return ApiResponse.success("Clear cart successfully", response);
    }
}
