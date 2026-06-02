package com.ndt.ecommerce.order.service;

import com.ndt.ecommerce.common.exception.BadRequestException;
import com.ndt.ecommerce.order.dto.request.UpdateOrderStatusRequest;
import com.ndt.ecommerce.order.dto.request.UpdatePaymentStatusRequest;
import com.ndt.ecommerce.order.dto.response.OrderResponse;
import com.ndt.ecommerce.order.entity.Order;
import com.ndt.ecommerce.order.entity.OrderItem;
import com.ndt.ecommerce.order.enums.OrderStatus;
import com.ndt.ecommerce.order.enums.PaymentMethod;
import com.ndt.ecommerce.order.enums.PaymentStatus;
import com.ndt.ecommerce.order.repository.OrderRepository;
import com.ndt.ecommerce.product.entity.Product;
import com.ndt.ecommerce.product.repository.ProductRepository;
import com.ndt.ecommerce.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AdminOrderServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private AdminOrderService adminOrderService;

    private Order testOrder;

    @BeforeEach
    void setUp() {
        User user = new User();
        user.setId(1L);

        testOrder = new Order();
        testOrder.setId(1L);
        testOrder.setOrderStatus(OrderStatus.PENDING);
        testOrder.setPaymentStatus(PaymentStatus.UNPAID);
        testOrder.setPaymentMethod(PaymentMethod.COD);
        testOrder.setUser(user);
        testOrder.setTotalAmount(BigDecimal.valueOf(100));
        testOrder.setItems(new ArrayList<>());
    }

    @Test
    void updateOrderStatus_pendingToConfirmed_shouldSuccess() {
        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest(OrderStatus.CONFIRMED, null);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(testOrder));
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);

        OrderResponse response = adminOrderService.updateOrderStatus(1L, request);

        assertThat(response.getOrderStatus()).isEqualTo(OrderStatus.CONFIRMED.name());
    }

    @Test
    void updateOrderStatus_pendingToDelivered_shouldThrowBadRequestException() {
        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest(OrderStatus.DELIVERED, null);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(testOrder));

        assertThrows(BadRequestException.class, () -> adminOrderService.updateOrderStatus(1L, request));
    }

    @Test
    void updateOrderStatus_cancel_shouldRestoreStock() {
        Product testProduct = new Product();
        testProduct.setId(1L);

        OrderItem cartItem = new OrderItem();
        cartItem.setProduct(testProduct);
        cartItem.setQuantity(2);
        testOrder.getItems().add(cartItem);

        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest(OrderStatus.CANCELLED, "Out of stock");
        when(orderRepository.findById(1L)).thenReturn(Optional.of(testOrder));
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);

        OrderResponse response = adminOrderService.updateOrderStatus(1L, request);

        assertThat(response.getOrderStatus()).isEqualTo(OrderStatus.CANCELLED.name());
        verify(productRepository).increaseStock(1L, 2);
    }

    @Test
    void updatePaymentStatus_unpaidToPaid_shouldSuccess() {
        UpdatePaymentStatusRequest request = new UpdatePaymentStatusRequest(PaymentStatus.PAID);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(testOrder));
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);

        OrderResponse response = adminOrderService.updatePaymentStatus(1L, request);

        assertThat(response.getPaymentStatus()).isEqualTo(PaymentStatus.PAID.name());
    }

    @Test
    void updatePaymentStatus_invalidTransition_shouldThrowBadRequestException() {
        testOrder.setPaymentStatus(PaymentStatus.PAID);
        UpdatePaymentStatusRequest request = new UpdatePaymentStatusRequest(PaymentStatus.UNPAID);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(testOrder));

        assertThrows(BadRequestException.class, () -> adminOrderService.updatePaymentStatus(1L, request));
    }
}
