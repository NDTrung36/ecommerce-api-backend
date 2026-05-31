package com.ndt.ecommerce.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("E-commerce Backend API")
                        .version("v1.0.0")
                        .description("Backend API for E-commerce project using Spring Boot 3, Spring Security, JWT, JPA and MySQL."));
    }
}
