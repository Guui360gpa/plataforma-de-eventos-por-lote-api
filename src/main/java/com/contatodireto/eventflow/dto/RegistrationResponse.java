package com.contatodireto.eventflow.dto;

import com.contatodireto.eventflow.Enum.RegistrationStatus;
import com.contatodireto.eventflow.model.Registration;

import java.time.LocalDateTime;

public record RegistrationResponse(
        Long id,
        Long eventId,
        Long batchId,
        RegistrationStatus status,
        LocalDateTime createdAt
) {
    public static RegistrationResponse from(Registration registration) {
        return new RegistrationResponse(
                registration.getId(),
                registration.getEvent().getId(),
                registration.getBatch().getId(),
                registration.getStatus(),
                registration.getCreatedAt());
    }
}
