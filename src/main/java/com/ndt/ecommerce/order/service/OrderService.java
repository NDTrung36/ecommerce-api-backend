package com.ndt.ecommerce.order.service;

import com.ndt.ecommerce.cart.entity.Cart;
import com.ndt.ecommerce.cart.entity.CartItem;
import com.ndt.ecommerce.cart.repository.CartItemRepository;
import com.ndt.ecommerce.cart.repository.CartRepository;
import com.ndt.ecommerce.common.exception.BadRequestException;
import com.ndt.ecommerce.common.exception.ResourceNotFoundException;
import com.ndt.ecommerce.common.response.PageResponse;
import com.ndt.ecommerce.order.dto.request.CancelOrderRequest;
import com.ndt.ecommerce.order.dto.request.CheckoutRequest;
import com.ndt.ecommerce.order.dto.response.OrderItemResponse;
import com.ndt.ecommerce.order.dto.response.OrderResponse;
import com.ndt.ecommerce.order.dto.response.OrderSummaryResponse;
import com.ndt.ecommerce.order.entity.Order;
import com.ndt.ecommerce.order.entity.OrderItem;
import com.ndt.ecommerce.order.enums.OrderStatus;
import com.ndt.ecommerce.order.enums.PaymentStatus;
import com.ndt.ecommerce.order.repository.OrderRepository;
import com.ndt.ecommerce.order.util.OrderCodeGenerator;
import com.ndt.ecommerce.product.entity.Product;
import com.ndt.ecommerce.product.enums.ProductStatus;
import com.ndt.ecommerce.product.repository.ProductRepository;
import com.ndt.ecommerce.security.SecurityUtils;
import com.ndt.ecommerce.common.exception.ConflictException;
import com.ndt.ecommerce.idempotency.entity.IdempotencyKey;
import com.ndt.ecommerce.idempotency.entity.IdempotencyStatus;
import com.ndt.ecommerce.idempotency.repository.IdempotencyKeyRepository;
import com.ndt.ecommerce.idempotency.util.IdempotencyHelper;
import com.ndt.ecommerce.user.entity.User;
import com.ndt.ecommerce.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;

    @Autowired
    @Lazy
    private OrderService self;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "createdAt", "updatedAt", "totalAmount", "orderStatus"
    );

    private static final Set<OrderStatus> CANCELLABLE_STATUSES = Set.of(
            OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.PREPARING
    );

    /**
     * Checkout with Idempotency-Key support.
     */
    public OrderResponse checkout(CheckoutRequest request, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return self.checkout(request);
        }

        Long userId = SecurityUtils.getCurrentUserId();
        String requestHash = IdempotencyHelper.generateRequestHash(userId, request);

        IdempotencyKey keyRecord = idempotencyKeyRepository.findByUserIdAndIdempotencyKey(userId, idempotencyKey)
                .orElse(null);

        if (keyRecord != null) {
            if (!keyRecord.getRequestHash().equals(requestHash)) {
                throw new ConflictException("Idempotency key reused with different request");
            }
            if (keyRecord.getStatus() == IdempotencyStatus.SUCCESS && keyRecord.getOrderId() != null) {
                Order order = orderRepository.findByIdAndUserId(keyRecord.getOrderId(), userId)
                        .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
                return mapToOrderResponse(order);
            }
            if (keyRecord.getStatus() == IdempotencyStatus.PROCESSING) {
                throw new ConflictException("Request is already being processed");
            }
            if (keyRecord.getStatus() == IdempotencyStatus.FAILED) {
                throw new ConflictException("Previous request failed, please use a new Idempotency-Key");
            }
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (keyRecord == null) {
            keyRecord = IdempotencyKey.builder()
                    .user(user)
                    .idempotencyKey(idempotencyKey)
                    .requestHash(requestHash)
                    .status(IdempotencyStatus.PROCESSING)
                    .expiresAt(LocalDateTime.now().plusHours(24))
                    .build();
            try {
                keyRecord = idempotencyKeyRepository.save(keyRecord);
            } catch (DataIntegrityViolationException e) {
                keyRecord = idempotencyKeyRepository.findByUserIdAndIdempotencyKey(userId, idempotencyKey)
                        .orElseThrow(() -> new ConflictException("Request is already being processed"));

                if (!keyRecord.getRequestHash().equals(requestHash)) {
                    throw new ConflictException("Idempotency key reused with different request");
                }
                if (keyRecord.getStatus() == IdempotencyStatus.SUCCESS && keyRecord.getOrderId() != null) {
                    Order order = orderRepository.findByIdAndUserId(keyRecord.getOrderId(), userId)
                            .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
                    return mapToOrderResponse(order);
                }
                if (keyRecord.getStatus() == IdempotencyStatus.PROCESSING) {
                    throw new ConflictException("Request is already being processed");
                }
                if (keyRecord.getStatus() == IdempotencyStatus.FAILED) {
                    throw new ConflictException("Previous request failed, please use a new Idempotency-Key");
                }
            }
        }

        try {
            OrderResponse response = self.checkout(request);
            keyRecord.setOrderId(response.getId());
            keyRecord.setStatus(IdempotencyStatus.SUCCESS);
            idempotencyKeyRepository.save(keyRecord);
            return response;
        } catch (Exception e) {
            keyRecord.setStatus(IdempotencyStatus.FAILED);
            idempotencyKeyRepository.save(keyRecord);
            throw e;
        }
    }

    /**
     * Create an order from the current user's cart.
     * Backend controls all pricing — no product/price accepted from client.
     */
    @Transactional
    public OrderResponse checkout(CheckoutRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        // Get cart
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new BadRequestException("Cart is empty"));

        // Get cart items
        List<CartItem> cartItems = cartItemRepository.findByCartId(cart.getId());
        if (cartItems.isEmpty()) {
            throw new BadRequestException("Cart is empty");
        }

        // Generate unique order code
        String orderCode = generateUniqueOrderCode();

        // Build order
        Order order = Order.builder()
                .orderCode(orderCode)
                .user(user)
                .shippingFullName(request.getShippingFullName())
                .shippingPhone(request.getShippingPhone())
                .shippingAddress(request.getShippingAddress())
                .note(request.getNote())
                .orderStatus(OrderStatus.PENDING)
                .paymentMethod(request.getPaymentMethod())
                .paymentStatus(PaymentStatus.UNPAID)
                .build();

        // Process each cart item
        BigDecimal orderSubtotal = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();

        for (CartItem cartItem : cartItems) {
            Product product = cartItem.getProduct();

            // Validate product status
            if (product.getStatus() != ProductStatus.ACTIVE) {
                throw new BadRequestException("Product is not available: " + product.getName());
            }

            // Determine unit price (salePrice if available, otherwise price)
            BigDecimal unitPrice = (product.getSalePrice() != null)
                    ? product.getSalePrice()
                    : product.getPrice();

            BigDecimal itemSubtotal = unitPrice.multiply(BigDecimal.valueOf(cartItem.getQuantity()));

            // Decrease stock atomically
            int updated = productRepository.decreaseStock(
                    product.getId(), cartItem.getQuantity(), ProductStatus.ACTIVE);
            if (updated == 0) {
                throw new BadRequestException("Product is out of stock: " + product.getName());
            }

            // Create order item snapshot
            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .product(product)
                    .productName(product.getName())
                    .productSku(product.getSku())
                    .productThumbnail(product.getThumbnailUrl())
                    .unitPrice(unitPrice)
                    .quantity(cartItem.getQuantity())
                    .subtotal(itemSubtotal)
                    .build();

            orderItems.add(orderItem);
            orderSubtotal = orderSubtotal.add(itemSubtotal);
        }

        // Set order totals
        BigDecimal shippingFee = BigDecimal.ZERO;
        BigDecimal discountAmount = BigDecimal.ZERO;
        BigDecimal totalAmount = orderSubtotal.add(shippingFee).subtract(discountAmount);

        order.setSubtotal(orderSubtotal);
        order.setShippingFee(shippingFee);
        order.setDiscountAmount(discountAmount);
        order.setTotalAmount(totalAmount);
        order.getItems().addAll(orderItems);

        // Save order
        Order savedOrder = orderRepository.save(order);

        // Clear cart after successful order
        cartItemRepository.deleteByCartId(cart.getId());

        return mapToOrderResponse(savedOrder);
    }

    /**
     * Get order history for the current user with pagination.
     */
    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryResponse> getMyOrders(int page, int size, String sortBy, String sortDirection) {
        Long userId = SecurityUtils.getCurrentUserId();

        // Validate pagination params
        page = Math.max(page, 0);
        size = (size <= 0) ? 10 : Math.min(size, 100);

        // Validate sort field
        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            sortBy = "createdAt";
        }

        // Validate sort direction
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDirection)
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;

        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));
        Page<Order> orderPage = orderRepository.findByUserId(userId, pageable);

        Page<OrderSummaryResponse> responsePage = orderPage.map(this::mapToOrderSummaryResponse);
        return PageResponse.of(responsePage);
    }

    /**
     * Get order detail for the current user.
     * User can only see their own orders.
     */
    @Transactional(readOnly = true)
    public OrderResponse getMyOrderById(Long orderId) {
        Long userId = SecurityUtils.getCurrentUserId();

        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        return mapToOrderResponse(order);
    }

    /**
     * Cancel an order if it's in a cancellable status.
     * Restores stock for each order item.
     */
    @Transactional
    public OrderResponse cancelMyOrder(Long orderId, CancelOrderRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();

        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        // Check if order can be cancelled
        if (!CANCELLABLE_STATUSES.contains(order.getOrderStatus())) {
            throw new BadRequestException("Cannot cancel order with current status: " + order.getOrderStatus());
        }

        // Cancel order
        order.setOrderStatus(OrderStatus.CANCELLED);
        order.setCancelReason(
                (request.getReason() != null && !request.getReason().isBlank())
                        ? request.getReason()
                        : "Cancelled by user"
        );
        order.setCancelledAt(LocalDateTime.now());

        // Restore stock for each order item
        for (OrderItem item : order.getItems()) {
            if (item.getProduct() != null) {
                productRepository.increaseStock(item.getProduct().getId(), item.getQuantity());
            }
        }

        Order savedOrder = orderRepository.save(order);
        return mapToOrderResponse(savedOrder);
    }

    // ===== Private helper methods =====

    /**
     * Generate a unique order code with collision check.
     */
    private String generateUniqueOrderCode() {
        String orderCode;
        int attempts = 0;
        do {
            orderCode = OrderCodeGenerator.generate();
            attempts++;
            if (attempts > 10) {
                throw new RuntimeException("Failed to generate unique order code");
            }
        } while (orderRepository.existsByOrderCode(orderCode));
        return orderCode;
    }

    /**
     * Map Order entity to full OrderResponse DTO.
     */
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

    /**
     * Map OrderItem entity to OrderItemResponse DTO.
     */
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

    /**
     * Map Order entity to lightweight OrderSummaryResponse DTO.
     */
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
