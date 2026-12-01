package com.contatodireto.eventflow.service;

import com.contatodireto.eventflow.Enum.Status;
import com.contatodireto.eventflow.dto.BatchRequest;
import com.contatodireto.eventflow.dto.BatchResponse;
import com.contatodireto.eventflow.exception.BatchNotFoundException;
import com.contatodireto.eventflow.exception.EventNotFoundException;
import com.contatodireto.eventflow.exception.ForbiddenException;
import com.contatodireto.eventflow.exception.InvalidBatchException;
import com.contatodireto.eventflow.exception.InvalidTransitionException;
import com.contatodireto.eventflow.model.Event;
import com.contatodireto.eventflow.model.TicketBatch;
import com.contatodireto.eventflow.model.User;
import com.contatodireto.eventflow.repository.EventRepository;
import com.contatodireto.eventflow.repository.RegistrationRepository;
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
    private final RegistrationRepository registrationRepository;
    private final EventService eventService;
    private final Clock clock;

    @Transactional
    public BatchResponse create(Long eventId, BatchRequest request, User user) {
        Event event = editableEvent(eventId, user);
        validate(request);
        if (ticketBatchRepository.existsByEventAndBatchOrder(event, request.batchOrder())) {
            throw new InvalidBatchException("Batch order must be unique for the event.");
        }
        TicketBatch batch = new TicketBatch();
        batch.setEvent(event);
        batch.setTotAvailable(request.totQuantity());
        apply(batch, request);
        return toResponse(ticketBatchRepository.save(batch));
    }

    @Transactional
    public BatchResponse update(Long eventId, Long batchId, BatchRequest request, User user) {
        Event event = editableEvent(eventId, user);
        validate(request);
        // Travado para não perder uma inscrição ou cancelamento que aconteça ao mesmo tempo.
        TicketBatch batch = ticketBatchRepository.findByIdForUpdate(batchId)
                .filter(found -> found.getEvent().getId().equals(event.getId()))
                .orElseThrow(() -> new BatchNotFoundException("Batch not found."));
        if (ticketBatchRepository.existsByEventAndBatchOrderAndIdNot(event, request.batchOrder(), batchId)) {
            throw new InvalidBatchException("Batch order must be unique for the event.");
        }
        int sold = batch.getTotQuantity() - batch.getTotAvailable();
        if (request.totQuantity() < sold) {
            throw new InvalidBatchException("Batch quantity cannot be lower than the seats already sold.");
        }
        batch.setTotAvailable(request.totQuantity() - sold);
        apply(batch, request);
        return toResponse(ticketBatchRepository.save(batch));
    }

    @Transactional
    public void delete(Long eventId, Long batchId, User user) {
        Event event = editableEvent(eventId, user);
        TicketBatch batch = ticketBatchRepository.findById(batchId)
                .filter(found -> found.getEvent().getId().equals(event.getId()))
                .orElseThrow(() -> new BatchNotFoundException("Batch not found."));
        if (registrationRepository.existsByBatch_Id(batchId)) {
            throw new InvalidTransitionException("A batch with registrations cannot be removed.");
        }
        ticketBatchRepository.delete(batch);
    }

    @Transactional(readOnly = true)
    public List<BatchResponse> list(Long eventId, User current) {
        Event event = eventService.getVisible(eventId, current);
        LocalDateTime now = LocalDateTime.now(clock);
        return ticketBatchRepository.findByEventOrderByBatchOrderAsc(event).stream()
                .map(batch -> BatchResponse.from(batch, event, now))
                .toList();
    }

    private Event editableEvent(Long eventId, User user) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException("Event not found."));
        if (!event.getOrganizer().getId().equals(user.getId())) {
            throw new ForbiddenException("You are not allowed to perform this operation.");
        }
        if (event.getStatus() == Status.CANCELED) {
            throw new InvalidTransitionException("Batches of a canceled event cannot be changed.");
        }
        return event;
    }

    private void validate(BatchRequest request) {
        if (request.totQuantity() <= 0) {
            throw new InvalidBatchException("Batch quantity must be greater than zero.");
        }
        if (request.price().signum() < 0) {
            throw new InvalidBatchException("Batch price cannot be negative.");
        }
        if (!request.saleEnd().isAfter(request.saleStart())) {
            throw new InvalidBatchException("saleEnd must be after saleStart.");
        }
    }

    private void apply(TicketBatch batch, BatchRequest request) {
        batch.setName(request.name());
        batch.setPrice(request.price());
        batch.setTotQuantity(request.totQuantity());
        batch.setBatchOrder(request.batchOrder());
        batch.setSaleStart(request.saleStart());
        batch.setSaleEnd(request.saleEnd());
    }

    private BatchResponse toResponse(TicketBatch batch) {
        return BatchResponse.from(batch, batch.getEvent(), LocalDateTime.now(clock));
    }
}
