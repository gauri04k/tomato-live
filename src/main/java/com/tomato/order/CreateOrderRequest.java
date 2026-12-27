package com.tomato.order;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;

public record CreateOrderRequest(
    @NotNull Long customerId,
    @NotNull Long restaurantId,
    @NotNull @DecimalMin("0.01") BigDecimal total,
    @DecimalMin("-90.0") @DecimalMax("90.0") Double deliveryLatitude,
    @DecimalMin("-180.0") @DecimalMax("180.0") Double deliveryLongitude
) {}