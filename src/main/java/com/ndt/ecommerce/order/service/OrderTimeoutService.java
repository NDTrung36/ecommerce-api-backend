package com.ndt.ecommerce.order.service;

import com.ndt.ecommerce.order.config.OrderProperties;
import com.ndt.ecommerce.order.entity.Order;
import com.ndt.ecommerce.order.enums.OrderStatus;
import com.ndt.ecommerce.order.enums.PaymentMethod;
import com.ndt.ecommerce.order.enums.PaymentStatus;
import com.ndt.ecommerce.order.repository.OrderRepository;
import com.ndt.ecommerce.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderTimeoutService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final OrderProperties orderProperties;

    @Transactional
    public void cancelExpiredUnpaidBankTransferOrders() {
        LocalDateTime expiredBefore = LocalDateTime.now().minusMinutes(orderProperties.getPaymentTimeoutMinutes());
        
        List<Order> expiredOrders = orderRepository.findByOrderStatusAndPaymentMethodAndPaymentStatusAndCreatedAtBefore(
                OrderStatus.PENDING,
                PaymentMethod.BANK_TRANSFER,
                PaymentStatus.UNPAID,
                expiredBefore
        );

        if (expiredOrders.isEmpty()) {
            log.debug("No expired unpaid BANK_TRANSFER orders found.");
            return;
        }

        int count = 0;
        for (Order order : expiredOrders) {
            // Double check safety conditions
            if (order.getOrderStatus() == OrderStatus.PENDING &&
                order.getPaymentMethod() == PaymentMethod.BANK_TRANSFER &&
                order.getPaymentStatus() == PaymentStatus.UNPAID) {
                
                order.setOrderStatus(OrderStatus.CANCELLED);
                order.setCancelReason("PAYMENT_TIMEOUT");
                order.setCancelledAt(LocalDateTime.now());
                
                order.getItems().forEach(item -> {
                    if (item.getProduct() != null) {
                        productRepository.increaseStock(item.getProduct().getId(), item.getQuantity());
                    }
                });
                
                orderRepository.save(order);
                count++;
            }
        }
        
        if (count > 0) {
            log.info("Successfully cancelled {} expired BANK_TRANSFER orders.", count);
        }
    }
}
