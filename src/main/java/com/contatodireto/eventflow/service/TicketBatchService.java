package com.contatodireto.eventflow.service;

import com.contatodireto.eventflow.dto.BatchRequest;
import com.contatodireto.eventflow.dto.BatchResponse;
import com.contatodireto.eventflow.exception.EventNotFoundException;
import com.contatodireto.eventflow.exception.ForbiddenException;
import com.contatodireto.eventflow.exception.InvalidBatchException;
import com.contatodireto.eventflow.model.Event;
import com.contatodireto.eventflow.model.TicketBatch;
import com.contatodireto.eventflow.model.User;
import com.contatodireto.eventflow.repository.EventRepository;
import com.contatodireto.eventflow.repository.TicketBatchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TicketBatchService {

    private final TicketBatchRepository ticketBatchRepository;
    private final EventRepository eventRepository;
    private final Clock clock;

    @Transactional
    public TicketBatch create(Long eventId, BatchRequest request, User user) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException("Event not found."));
        if (!event.getOrganizer().getId().equals(user.getId())) {
            throw new ForbiddenException("You are not allowed to perform this operation.");
        }
        if (request.totQuantity() <= 0) {
            throw new InvalidBatchException("Batch quantity must be greater than zero.");
        }
        if (request.price().signum() < 0) {
            throw new InvalidBatchException("Batch price cannot be negative.");
        }
        if (!request.saleEnd().isAfter(request.saleStart())) {
            throw new InvalidBatchException("saleEnd must be after saleStart.");
        }
        if (ticketBatchRepository.existsByEventAndBatchOrder(event, request.batchOrder())) {
            throw new InvalidBatchException("Batch order must be unique for the event.");
        }

        TicketBatch batch = new TicketBatch();
        batch.setEvent(event);
        batch.setName(request.name());
        batch.setPrice(request.price());
        batch.setTotQuantity(request.totQuantity());
        batch.setTotAvailable(request.totQuantity());
        batch.setBatchOrder(request.batchOrder());
        batch.setSaleStart(request.saleStart());
        batch.setSaleEnd(request.saleEnd());
        return ticketBatchRepository.save(batch);
    }

    @Transactional(readOnly = true)
    public List<BatchResponse> list(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException("Event not found."));
        LocalDateTime now = LocalDateTime.now(clock);
        return ticketBatchRepository.findByEventOrderByBatchOrderAsc(event).stream()
                .map(batch -> BatchResponse.from(batch, event, now))
                .toList();
    }

    public boolean isOnSale(Event event, TicketBatch batch, LocalDateTime now) {
        return BatchResponse.from(batch, event, now).onSale();
    }
}
