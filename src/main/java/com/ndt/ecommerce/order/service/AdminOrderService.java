package com.ndt.ecommerce.order.service;

import com.ndt.ecommerce.common.exception.BadRequestException;
import com.ndt.ecommerce.common.exception.ResourceNotFoundException;
import com.ndt.ecommerce.common.response.PageResponse;
import com.ndt.ecommerce.order.dto.request.UpdateOrderStatusRequest;
import com.ndt.ecommerce.order.dto.request.UpdatePaymentStatusRequest;
import com.ndt.ecommerce.order.dto.response.OrderItemResponse;
import com.ndt.ecommerce.order.dto.response.OrderResponse;
import com.ndt.ecommerce.order.dto.response.OrderSummaryResponse;
import com.ndt.ecommerce.order.entity.Order;
import com.ndt.ecommerce.order.entity.OrderItem;
import com.ndt.ecommerce.order.enums.OrderStatus;
import com.ndt.ecommerce.order.enums.PaymentMethod;
import com.ndt.ecommerce.order.enums.PaymentStatus;
import com.ndt.ecommerce.order.repository.OrderRepository;
import com.ndt.ecommerce.order.specification.OrderSpecification;
import com.ndt.ecommerce.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AdminOrderService {

    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 10;
    private static final int MAX_SIZE = 100;
    private static final String DEFAULT_SORT_BY = "createdAt";
    private static final String DEFAULT_SORT_DIRECTION = "desc";
    private static final String DEFAULT_ADMIN_CANCEL_REASON = "Cancelled by admin";

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "createdAt",
            "updatedAt",
            "totalAmount",
            "orderStatus",
            "paymentStatus"
    );

    private static final Set<OrderStatus> CANCELLABLE_STATUSES = Set.of(
            OrderStatus.PENDING,
            OrderStatus.CONFIRMED,
            OrderStatus.PREPARING
    );

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryResponse> getAdminOrders(OrderStatus orderStatus,
                                                             PaymentStatus paymentStatus,
                                                             PaymentMethod paymentMethod,
                                                             Long userId,
                                                             String keyword,
                                                             int page,
                                                             int size,
                                                             String sortBy,
                                                             String sortDirection) {
        Pageable pageable = buildPageable(page, size, sortBy, sortDirection);

        Specification<Order> specification = Specification
                .where(OrderSpecification.hasOrderStatus(orderStatus))
                .and(OrderSpecification.hasPaymentStatus(paymentStatus))
                .and(OrderSpecification.hasPaymentMethod(paymentMethod))
                .and(OrderSpecification.hasUserId(userId))
                .and(OrderSpecification.containsKeyword(keyword));

        Page<Order> orderPage = orderRepository.findAll(specification, pageable);
        Page<OrderSummaryResponse> responsePage = orderPage.map(this::mapToOrderSummaryResponse);

        return PageResponse.of(responsePage);
    }

    @Transactional(readOnly = true)
    public OrderResponse getAdminOrderById(Long orderId) {
        Order order = getOrderById(orderId);
        return mapToOrderResponse(order);
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long orderId, UpdateOrderStatusRequest request) {
        Order order = getOrderById(orderId);
        OrderStatus targetStatus = request.getStatus();

        if (targetStatus == OrderStatus.CANCELLED) {
            cancelOrderByAdmin(order, request.getReason());
        } else {
            updateNonCancelledOrderStatus(order, targetStatus);
        }

        Order savedOrder = orderRepository.save(order);
        return mapToOrderResponse(savedOrder);
    }

    @Transactional
    public OrderResponse updatePaymentStatus(Long orderId, UpdatePaymentStatusRequest request) {
        Order order = getOrderById(orderId);
        PaymentStatus currentStatus = order.getPaymentStatus();
        PaymentStatus targetStatus = request.getPaymentStatus();

        if (order.getOrderStatus() == OrderStatus.CANCELLED
                && currentStatus == PaymentStatus.UNPAID
                && targetStatus == PaymentStatus.PAID) {
            throw new BadRequestException("Cannot mark cancelled order as paid");
        }

        if (!isValidPaymentStatusTransition(currentStatus, targetStatus)) {
            throw new BadRequestException("Invalid payment status transition");
        }

        if (currentStatus == PaymentStatus.PAID
                && targetStatus == PaymentStatus.REFUNDED
                && order.getOrderStatus() != OrderStatus.CANCELLED) {
            throw new BadRequestException("Cannot refund an order that is not cancelled");
        }

        order.setPaymentStatus(targetStatus);

        Order savedOrder = orderRepository.save(order);
        return mapToOrderResponse(savedOrder);
    }

    private void cancelOrderByAdmin(Order order, String reason) {
        if (!CANCELLABLE_STATUSES.contains(order.getOrderStatus())) {
            throw new BadRequestException("Cannot cancel order with current status");
        }

        order.setOrderStatus(OrderStatus.CANCELLED);
        order.setCancelReason(StringUtils.hasText(reason) ? reason.trim() : DEFAULT_ADMIN_CANCEL_REASON);
        order.setCancelledAt(LocalDateTime.now());

        for (OrderItem item : order.getItems()) {
            if (item.getProduct() != null) {
                productRepository.increaseStock(item.getProduct().getId(), item.getQuantity());
            }
        }
    }

    private void updateNonCancelledOrderStatus(Order order, OrderStatus targetStatus) {
        OrderStatus currentStatus = order.getOrderStatus();

        if (!isValidOrderStatusTransition(currentStatus, targetStatus)) {
            throw new BadRequestException("Invalid order status transition");
        }

        order.setOrderStatus(targetStatus);
        if (targetStatus == OrderStatus.DELIVERED && order.getPaymentMethod() == PaymentMethod.COD) {
            order.setPaymentStatus(PaymentStatus.PAID);
        }
    }

    private boolean isValidOrderStatusTransition(OrderStatus currentStatus, OrderStatus targetStatus) {
        return switch (currentStatus) {
            case PENDING -> targetStatus == OrderStatus.CONFIRMED;
            case CONFIRMED -> targetStatus == OrderStatus.PREPARING;
            case PREPARING -> targetStatus == OrderStatus.SHIPPING;
            case SHIPPING -> targetStatus == OrderStatus.DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }

    private boolean isValidPaymentStatusTransition(PaymentStatus currentStatus, PaymentStatus targetStatus) {
        return switch (currentStatus) {
            case UNPAID -> targetStatus == PaymentStatus.PAID || targetStatus == PaymentStatus.FAILED;
            case PAID -> targetStatus == PaymentStatus.REFUNDED;
            case FAILED, REFUNDED -> false;
        };
    }

    private Pageable buildPageable(int page, int size, String sortBy, String sortDirection) {
        int sanitizedPage = Math.max(page, DEFAULT_PAGE);
        int sanitizedSize = sanitizeSize(size);
        String sanitizedSortBy = sanitizeSortBy(sortBy);
        String sanitizedSortDirection = sanitizeSortDirection(sortDirection);

        Sort sort = Sort.Direction.ASC.name().equalsIgnoreCase(sanitizedSortDirection)
                ? Sort.by(sanitizedSortBy).ascending()
                : Sort.by(sanitizedSortBy).descending();
        return PageRequest.of(sanitizedPage, sanitizedSize, sort);
    }

    private int sanitizeSize(int size) {
        if (size <= 0) {
            return DEFAULT_SIZE;
        }
        return Math.min(size, MAX_SIZE);
    }

    private String sanitizeSortBy(String sortBy) {
        return sortBy != null && ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : DEFAULT_SORT_BY;
    }

    private String sanitizeSortDirection(String sortDirection) {
        return Sort.Direction.ASC.name().equalsIgnoreCase(sortDirection)
                || Sort.Direction.DESC.name().equalsIgnoreCase(sortDirection)
                ? sortDirection
                : DEFAULT_SORT_DIRECTION;
    }

    private Order getOrderById(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    }

    private OrderResponse mapToOrderResponse(Order order) {
        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(this::mapToOrderItemResponse)
                .toList();

        return OrderResponse.builder()
                .id(order.getId())
                .orderCode(order.getOrderCode())
                .userId(order.getUser().getId())
                .shippingFullName(order.getShippingFullName())
                .shippingPhone(order.getShippingPhone())
                .shippingAddress(order.getShippingAddress())
                .note(order.getNote())
                .subtotal(order.getSubtotal())
                .shippingFee(order.getShippingFee())
                .discountAmount(order.getDiscountAmount())
                .totalAmount(order.getTotalAmount())
                .orderStatus(order.getOrderStatus().name())
                .paymentMethod(order.getPaymentMethod().name())
                .paymentStatus(order.getPaymentStatus().name())
                .cancelReason(order.getCancelReason())
                .cancelledAt(order.getCancelledAt())
                .items(itemResponses)
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }

    private OrderItemResponse mapToOrderItemResponse(OrderItem item) {
        return OrderItemResponse.builder()
                .id(item.getId())
                .productId(item.getProduct() != null ? item.getProduct().getId() : null)
                .productName(item.getProductName())
                .productSku(item.getProductSku())
                .productThumbnail(item.getProductThumbnail())
                .unitPrice(item.getUnitPrice())
                .quantity(item.getQuantity())
                .subtotal(item.getSubtotal())
                .build();
    }

    private OrderSummaryResponse mapToOrderSummaryResponse(Order order) {
        int totalItems = order.getItems().stream()
                .mapToInt(OrderItem::getQuantity)
                .sum();

        return OrderSummaryResponse.builder()
                .id(order.getId())
                .orderCode(order.getOrderCode())
                .totalAmount(order.getTotalAmount())
                .orderStatus(order.getOrderStatus().name())
                .paymentMethod(order.getPaymentMethod().name())
                .paymentStatus(order.getPaymentStatus().name())
                .totalItems(totalItems)
                .createdAt(order.getCreatedAt())
                .build();
    }
}
