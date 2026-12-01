package com.contatodireto.eventflow.dto;

import com.contatodireto.eventflow.Enum.RegistrationStatus;
import com.contatodireto.eventflow.model.Registration;

import java.time.LocalDateTime;

public record RegistrationResponse(
        Long id,
        Long eventId,
        String eventTitle,
        LocalDateTime eventStartDate,
        Long batchId,
        String batchName,
        RegistrationStatus status,
        LocalDateTime createdAt
) {
    public static RegistrationResponse from(Registration registration) {
        return new RegistrationResponse(
                registration.getId(),
                registration.getEvent().getId(),
                registration.getEvent().getTitle(),
                registration.getEvent().getStartDate(),
                registration.getBatch().getId(),
                registration.getBatch().getName(),
                registration.getStatus(),
                registration.getCreatedAt());
    }
}
