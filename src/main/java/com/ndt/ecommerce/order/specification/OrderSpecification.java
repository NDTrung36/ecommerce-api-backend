package com.ndt.ecommerce.order.specification;

import com.ndt.ecommerce.order.entity.Order;
import com.ndt.ecommerce.order.enums.OrderStatus;
import com.ndt.ecommerce.order.enums.PaymentMethod;
import com.ndt.ecommerce.order.enums.PaymentStatus;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class OrderSpecification {

    private OrderSpecification() {
    }

    public static Specification<Order> hasOrderStatus(OrderStatus orderStatus) {
        return (root, query, criteriaBuilder) -> orderStatus == null
                ? null
                : criteriaBuilder.equal(root.get("orderStatus"), orderStatus);
    }

    public static Specification<Order> hasPaymentStatus(PaymentStatus paymentStatus) {
        return (root, query, criteriaBuilder) -> paymentStatus == null
                ? null
                : criteriaBuilder.equal(root.get("paymentStatus"), paymentStatus);
    }

    public static Specification<Order> hasPaymentMethod(PaymentMethod paymentMethod) {
        return (root, query, criteriaBuilder) -> paymentMethod == null
                ? null
                : criteriaBuilder.equal(root.get("paymentMethod"), paymentMethod);
    }

    public static Specification<Order> hasUserId(Long userId) {
        return (root, query, criteriaBuilder) -> userId == null
                ? null
                : criteriaBuilder.equal(root.get("user").get("id"), userId);
    }

    public static Specification<Order> containsKeyword(String keyword) {
        return (root, query, criteriaBuilder) -> {
            if (!StringUtils.hasText(keyword)) {
                return null;
            }

            String keywordPattern = "%" + keyword.trim().toLowerCase() + "%";
            return criteriaBuilder.or(
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("orderCode")), keywordPattern),
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("shippingFullName")), keywordPattern),
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("shippingPhone")), keywordPattern)
            );
        };
    }
}
