package com.ndt.ecommerce.cart.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartItemResponse {

    private Long itemId;
    private Long productId;
    private String productName;
    private String productSlug;
    private String productSku;
    private String productThumbnail;
    private BigDecimal originalPrice;
    private BigDecimal salePrice;
    private BigDecimal unitPrice;
    private Integer quantity;
    private BigDecimal subtotal;
    private Integer stockQuantity;
    private String productStatus;
}
