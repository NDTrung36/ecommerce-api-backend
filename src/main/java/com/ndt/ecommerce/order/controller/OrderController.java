package com.ndt.ecommerce.order.controller;

import com.ndt.ecommerce.common.response.ApiResponse;
import com.ndt.ecommerce.common.response.PageResponse;
import com.ndt.ecommerce.order.dto.request.CancelOrderRequest;
import com.ndt.ecommerce.order.dto.request.CheckoutRequest;
import com.ndt.ecommerce.order.dto.response.OrderResponse;
import com.ndt.ecommerce.order.dto.response.OrderSummaryResponse;
import com.ndt.ecommerce.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Checkout and Order Management APIs")
@SecurityRequirement(name = "bearerAuth")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create order from cart (checkout)")
    public ApiResponse<OrderResponse> checkout(
            @Valid @RequestBody CheckoutRequest request,
            @io.swagger.v3.oas.annotations.Parameter(description = "Idempotency key to prevent duplicate orders on retry")
            @org.springframework.web.bind.annotation.RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        
        if (idempotencyKey != null && idempotencyKey.isBlank()) {
            throw new com.ndt.ecommerce.common.exception.BadRequestException("Invalid Idempotency-Key");
        }
        
        OrderResponse response = orderService.checkout(request, idempotencyKey);
        return ApiResponse.success("Create order successfully", response);
    }

    @GetMapping("/my-orders")
    @Operation(summary = "Get current user's order history")
    public ApiResponse<PageResponse<OrderSummaryResponse>> getMyOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDirection) {
        PageResponse<OrderSummaryResponse> response = orderService.getMyOrders(page, size, sortBy, sortDirection);
        return ApiResponse.success("Get my orders successfully", response);
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Get order detail by ID")
    public ApiResponse<OrderResponse> getMyOrderById(@PathVariable Long orderId) {
        OrderResponse response = orderService.getMyOrderById(orderId);
        return ApiResponse.success("Get order successfully", response);
    }

    @PatchMapping("/{orderId}/cancel")
    @Operation(summary = "Cancel an order")
    public ApiResponse<OrderResponse> cancelMyOrder(
            @PathVariable Long orderId,
            @Valid @RequestBody CancelOrderRequest request) {
        OrderResponse response = orderService.cancelMyOrder(orderId, request);
        return ApiResponse.success("Cancel order successfully", response);
    }
}
