package com.ndt.ecommerce.order.service;

import com.ndt.ecommerce.cart.entity.Cart;
import com.ndt.ecommerce.cart.entity.CartItem;
import com.ndt.ecommerce.cart.repository.CartItemRepository;
import com.ndt.ecommerce.cart.repository.CartRepository;
import com.ndt.ecommerce.common.exception.BadRequestException;
import com.ndt.ecommerce.common.exception.ConflictException;
import com.ndt.ecommerce.idempotency.entity.IdempotencyKey;
import com.ndt.ecommerce.idempotency.entity.IdempotencyStatus;
import com.ndt.ecommerce.idempotency.repository.IdempotencyKeyRepository;
import com.ndt.ecommerce.order.dto.request.CancelOrderRequest;
import com.ndt.ecommerce.order.dto.request.CheckoutRequest;
import com.ndt.ecommerce.order.dto.response.OrderResponse;
import com.ndt.ecommerce.order.entity.Order;
import com.ndt.ecommerce.order.enums.OrderStatus;
import com.ndt.ecommerce.order.enums.PaymentMethod;
import com.ndt.ecommerce.order.repository.OrderRepository;
import com.ndt.ecommerce.product.entity.Product;
import com.ndt.ecommerce.product.enums.ProductStatus;
import com.ndt.ecommerce.product.repository.ProductRepository;
import com.ndt.ecommerce.security.SecurityUtils;
import com.ndt.ecommerce.user.entity.User;
import com.ndt.ecommerce.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private CartRepository cartRepository;
    @Mock
    private CartItemRepository cartItemRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private IdempotencyKeyRepository idempotencyKeyRepository;
    @Mock
    private OrderService self;

    @InjectMocks
    private OrderService orderService;

    private MockedStatic<SecurityUtils> securityUtilsMock;
    private User testUser;
    private Cart testCart;
    private CheckoutRequest checkoutRequest;

    @BeforeEach
    void setUp() {
        securityUtilsMock = mockStatic(SecurityUtils.class);
        securityUtilsMock.when(SecurityUtils::getCurrentUserId).thenReturn(1L);

        org.springframework.test.util.ReflectionTestUtils.setField(orderService, "self", self);

        testUser = new User();
        testUser.setId(1L);

        testCart = new Cart();
        testCart.setId(1L);

        checkoutRequest = new CheckoutRequest();
        checkoutRequest.setShippingFullName("Test User");
        checkoutRequest.setShippingPhone("0123456789");
        checkoutRequest.setShippingAddress("Test Address");
        checkoutRequest.setPaymentMethod(PaymentMethod.COD);
    }

    @AfterEach
    void tearDown() {
        securityUtilsMock.close();
    }

    @Test
    void checkout_emptyCart_shouldThrowBadRequestException() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(testCart));
        when(cartItemRepository.findByCartId(1L)).thenReturn(new ArrayList<>());

        assertThrows(BadRequestException.class, () -> orderService.checkout(checkoutRequest));
    }

    @Test
    void checkout_idempotency_retrySameKeySameHash_shouldReturnOldOrder() throws Exception {
        String hash = com.ndt.ecommerce.idempotency.util.IdempotencyHelper.generateRequestHash(1L, checkoutRequest);
        IdempotencyKey key = new IdempotencyKey();
        key.setIdempotencyKey("key-123");
        key.setRequestHash(hash);
        key.setStatus(IdempotencyStatus.SUCCESS);
        key.setOrderId(99L);
        
        Order oldOrder = new Order();
        oldOrder.setId(99L);
        oldOrder.setOrderStatus(OrderStatus.PENDING);
        oldOrder.setPaymentMethod(PaymentMethod.COD);
        oldOrder.setUser(testUser);

        when(idempotencyKeyRepository.findByUserIdAndIdempotencyKey(1L, "key-123"))
                .thenReturn(Optional.of(key));
        
        OrderResponse mockedResponse = new OrderResponse();
        mockedResponse.setId(99L);
        when(self.getMyOrderById(99L)).thenReturn(mockedResponse);

        OrderResponse response = orderService.checkout(checkoutRequest, "key-123");

        assertThat(response.getId()).isEqualTo(99L);
        verify(self, never()).checkout(any(), any()); // should not call inner checkout
    }

    @Test
    void checkout_idempotency_sameKeyDifferentHash_shouldThrowConflictException() throws Exception {
        IdempotencyKey key = new IdempotencyKey();
        key.setIdempotencyKey("key-123");
        key.setRequestHash("different-hash");
        key.setStatus(IdempotencyStatus.SUCCESS);

        when(idempotencyKeyRepository.findByUserIdAndIdempotencyKey(1L, "key-123"))
                .thenReturn(Optional.of(key));

        assertThrows(ConflictException.class, () -> orderService.checkout(checkoutRequest, "key-123"));
    }

    @Test
    void checkout_outOfStock_shouldThrowBadRequestException() {
        Product testProduct = new Product();
        testProduct.setId(1L);
        testProduct.setStatus(ProductStatus.ACTIVE);
        testProduct.setPrice(BigDecimal.valueOf(100));

        CartItem cartItem = new CartItem();
        cartItem.setProduct(testProduct);
        cartItem.setQuantity(2);

        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(testCart));
        when(cartItemRepository.findByCartId(1L)).thenReturn(List.of(cartItem));
        when(productRepository.decreaseStock(anyLong(), anyInt(), any())).thenReturn(0);

        assertThrows(BadRequestException.class, () -> orderService.checkout(checkoutRequest));
    }

    @Test
    void checkout_success_shouldCreateOrderAndClearCart() {
        Product testProduct = new Product();
        testProduct.setId(1L);
        testProduct.setStatus(ProductStatus.ACTIVE);
        testProduct.setPrice(BigDecimal.valueOf(100));

        CartItem cartItem = new CartItem();
        cartItem.setProduct(testProduct);
        cartItem.setQuantity(2);

        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(testCart));
        when(cartItemRepository.findByCartId(1L)).thenReturn(List.of(cartItem));
        when(productRepository.decreaseStock(anyLong(), anyInt(), any())).thenReturn(1);
        
        Order savedOrder = new Order();
        savedOrder.setId(10L);
        savedOrder.setUser(testUser);
        savedOrder.setOrderStatus(OrderStatus.PENDING);
        savedOrder.setPaymentMethod(PaymentMethod.COD);
        savedOrder.setItems(new ArrayList<>());
        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);

        OrderResponse response = orderService.checkout(checkoutRequest);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(10L);
        verify(orderRepository).save(any(Order.class));
        verify(cartItemRepository).deleteByCartId(1L);
    }

    @Test
    void cancelMyOrder_pendingOrder_shouldCancelAndRestoreStock() {
        Order order = new Order();
        order.setId(1L);
        order.setOrderStatus(OrderStatus.PENDING);
        order.setPaymentMethod(PaymentMethod.COD);
        order.setUser(testUser);
        
        CancelOrderRequest request = new CancelOrderRequest();
        request.setReason("Changed my mind");

        when(orderRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenReturn(order);

        OrderResponse response = orderService.cancelMyOrder(1L, request);

        assertThat(response.getOrderStatus()).isEqualTo(OrderStatus.CANCELLED.name());
        assertThat(order.getCancelReason()).isEqualTo("Changed my mind");
    }

    @Test
    void cancelMyOrder_cancelledOrder_shouldThrowBadRequestException() {
        Order order = new Order();
        order.setId(1L);
        order.setOrderStatus(OrderStatus.CANCELLED);
        order.setPaymentMethod(PaymentMethod.COD);
        
        CancelOrderRequest request = new CancelOrderRequest();

        when(orderRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(order));

        assertThrows(BadRequestException.class, () -> orderService.cancelMyOrder(1L, request));
    }
}
