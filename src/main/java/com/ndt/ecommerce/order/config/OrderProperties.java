package com.ndt.ecommerce.order.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.order")
@Getter
@Setter
public class OrderProperties {
    private Integer paymentTimeoutMinutes = 30;
    private Long paymentTimeoutSchedulerFixedRateMs = 900000L;
}
