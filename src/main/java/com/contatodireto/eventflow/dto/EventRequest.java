package com.contatodireto.eventflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record EventRequest(
        @NotBlank String title,
        @NotBlank String description,
        @NotBlank String local,
        @NotNull LocalDateTime dateStart,
        @NotNull LocalDateTime dateEnd
) {
}
