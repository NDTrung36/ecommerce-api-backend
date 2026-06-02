package com.ndt.ecommerce.config;

import com.ndt.ecommerce.order.config.OrderProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@EnableConfigurationProperties(OrderProperties.class)
public class SchedulingConfig {
}
