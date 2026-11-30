package com.contatodireto.eventflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BatchRequest(
        @NotBlank String name,
        @NotNull BigDecimal price,
        @NotNull Integer totQuantity,
        @NotNull Integer batchOrder,
        @NotNull LocalDateTime saleStart,
        @NotNull LocalDateTime saleEnd
) {
}
