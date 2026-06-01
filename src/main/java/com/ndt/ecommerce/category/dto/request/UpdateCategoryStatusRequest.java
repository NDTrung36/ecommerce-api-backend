package com.ndt.ecommerce.category.dto.request;

import com.ndt.ecommerce.category.enums.CategoryStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateCategoryStatusRequest {

    @NotNull(message = "Status is required")
    private CategoryStatus status;
}
