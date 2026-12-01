package com.contatodireto.eventflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record EventRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 255) String description,
        @NotBlank @Size(max = 150) String local,
        @NotNull LocalDateTime dateStart,
        @NotNull LocalDateTime dateEnd
) {
}
