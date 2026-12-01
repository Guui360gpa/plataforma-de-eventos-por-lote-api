package com.contatodireto.eventflow.dto;

import com.contatodireto.eventflow.Enum.Status;
import com.contatodireto.eventflow.model.Event;
import com.contatodireto.eventflow.model.TicketBatch;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BatchResponse(
        Long id,
        Long eventId,
        String name,
        BigDecimal price,
        Integer totQuantity,
        Integer totAvailable,
        Integer batchOrder,
        LocalDateTime saleStart,
        LocalDateTime saleEnd,
        boolean onSale
) {
    public static BatchResponse from(TicketBatch batch, Event event, LocalDateTime now) {
        boolean onSale = event.getStatus() == Status.PUBLISHED
                && batch.getTotAvailable() > 0
                && !now.isBefore(batch.getSaleStart())
                && !now.isAfter(batch.getSaleEnd());
        return new BatchResponse(
                batch.getId(),
                event.getId(),
                batch.getName(),
                batch.getPrice(),
                batch.getTotQuantity(),
                batch.getTotAvailable(),
                batch.getBatchOrder(),
                batch.getSaleStart(),
                batch.getSaleEnd(),
                onSale);
    }
}
