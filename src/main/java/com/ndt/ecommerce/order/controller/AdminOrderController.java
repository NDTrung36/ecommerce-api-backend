package com.ndt.ecommerce.order.controller;

import com.ndt.ecommerce.common.response.ApiResponse;
import com.ndt.ecommerce.common.response.PageResponse;
import com.ndt.ecommerce.order.dto.request.UpdateOrderStatusRequest;
import com.ndt.ecommerce.order.dto.request.UpdatePaymentStatusRequest;
import com.ndt.ecommerce.order.dto.response.OrderResponse;
import com.ndt.ecommerce.order.dto.response.OrderSummaryResponse;
import com.ndt.ecommerce.order.enums.OrderStatus;
import com.ndt.ecommerce.order.enums.PaymentMethod;
import com.ndt.ecommerce.order.enums.PaymentStatus;
import com.ndt.ecommerce.order.service.AdminOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/orders")
@RequiredArgsConstructor
@Tag(name = "Admin Orders", description = "Admin Order Management APIs")
@SecurityRequirement(name = "bearerAuth")
public class AdminOrderController {

    private final AdminOrderService adminOrderService;

    @GetMapping
    @Operation(
            summary = "Get admin orders",
            description = "Filter all orders by order status, payment status, payment method, user id, keyword, pagination, and sorting."
    )
    public ApiResponse<PageResponse<OrderSummaryResponse>> getAdminOrders(
            @Parameter(description = "Filter by order status")
            @RequestParam(required = false) OrderStatus orderStatus,
            @Parameter(description = "Filter by payment status")
            @RequestParam(required = false) PaymentStatus paymentStatus,
            @Parameter(description = "Filter by payment method")
            @RequestParam(required = false) PaymentMethod paymentMethod,
            @Parameter(description = "Filter by user id")
            @RequestParam(required = false) Long userId,
            @Parameter(description = "Search by order code, shipping full name, or shipping phone")
            @RequestParam(required = false) String keyword,
            @Parameter(description = "Page index, defaults to 0 when negative")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size, clamped to 1..100 with default 10")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Sort field: createdAt, updatedAt, totalAmount, orderStatus, paymentStatus")
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @Parameter(description = "Sort direction: asc or desc")
            @RequestParam(defaultValue = "desc") String sortDirection) {

        PageResponse<OrderSummaryResponse> response = adminOrderService.getAdminOrders(
                orderStatus,
                paymentStatus,
                paymentMethod,
                userId,
                keyword,
                page,
                size,
                sortBy,
                sortDirection
        );
        return ApiResponse.success("Get admin orders successfully", response);
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Get admin order by id")
    public ApiResponse<OrderResponse> getAdminOrderById(@PathVariable Long orderId) {
        OrderResponse response = adminOrderService.getAdminOrderById(orderId);
        return ApiResponse.success("Get admin order successfully", response);
    }

    @PatchMapping("/{orderId}/status")
    @Operation(summary = "Update order status")
    public ApiResponse<OrderResponse> updateOrderStatus(
            @PathVariable Long orderId,
            @Valid @RequestBody UpdateOrderStatusRequest request) {
        OrderResponse response = adminOrderService.updateOrderStatus(orderId, request);
        return ApiResponse.success("Update order status successfully", response);
    }

    @PatchMapping("/{orderId}/payment-status")
    @Operation(summary = "Update payment status")
    public ApiResponse<OrderResponse> updatePaymentStatus(
            @PathVariable Long orderId,
            @Valid @RequestBody UpdatePaymentStatusRequest request) {
        OrderResponse response = adminOrderService.updatePaymentStatus(orderId, request);
        return ApiResponse.success("Update payment status successfully", response);
    }
}
