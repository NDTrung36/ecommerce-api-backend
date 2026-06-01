package com.ndt.ecommerce.order.dto.request;

import com.ndt.ecommerce.order.enums.PaymentMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CheckoutRequest {

    @NotBlank(message = "Shipping full name is required")
    @Size(max = 100, message = "Shipping full name must not exceed 100 characters")
    private String shippingFullName;

    @NotBlank(message = "Shipping phone is required")
    @Size(max = 15, message = "Shipping phone must not exceed 15 characters")
    private String shippingPhone;

    @NotBlank(message = "Shipping address is required")
    @Size(max = 500, message = "Shipping address must not exceed 500 characters")
    private String shippingAddress;

    @Size(max = 1000, message = "Note must not exceed 1000 characters")
    private String note;

    @NotNull(message = "Payment method is required")
    private PaymentMethod paymentMethod;
}
