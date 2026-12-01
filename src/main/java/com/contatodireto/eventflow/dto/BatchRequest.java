package com.contatodireto.eventflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BatchRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull @PositiveOrZero BigDecimal price,
        @NotNull @Positive Integer totQuantity,
        @NotNull @Positive Integer batchOrder,
        @NotNull LocalDateTime saleStart,
        @NotNull LocalDateTime saleEnd
) {
}
