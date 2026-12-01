package com.contatodireto.eventflow.dto;

import com.contatodireto.eventflow.Enum.Status;
import com.contatodireto.eventflow.model.Event;

import java.time.LocalDateTime;

public record EventResponse(
        Long id,
        Long organizerId,
        String organizerName,
        String title,
        String description,
        String local,
        LocalDateTime startDate,
        LocalDateTime endDate,
        Status status
) {
    public static EventResponse from(Event event) {
        return new EventResponse(
                event.getId(),
                event.getOrganizer().getId(),
                event.getOrganizer().getName(),
                event.getTitle(),
                event.getDescription(),
                event.getLocal(),
                event.getStartDate(),
                event.getEndDate(),
                event.getStatus());
    }
}
