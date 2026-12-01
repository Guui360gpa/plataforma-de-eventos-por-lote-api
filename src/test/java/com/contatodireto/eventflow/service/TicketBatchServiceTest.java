package com.contatodireto.eventflow.service;

import com.contatodireto.eventflow.Enum.Role;
import com.contatodireto.eventflow.Enum.Status;
import com.contatodireto.eventflow.dto.BatchRequest;
import com.contatodireto.eventflow.exception.ForbiddenException;
import com.contatodireto.eventflow.exception.InvalidBatchException;
import com.contatodireto.eventflow.exception.InvalidTransitionException;
import com.contatodireto.eventflow.model.Event;
import com.contatodireto.eventflow.model.TicketBatch;
import com.contatodireto.eventflow.model.User;
import com.contatodireto.eventflow.repository.EventRepository;
import com.contatodireto.eventflow.repository.RegistrationRepository;
import com.contatodireto.eventflow.repository.TicketBatchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static com.contatodireto.eventflow.service.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketBatchServiceTest {

    @Mock TicketBatchRepository ticketBatchRepository;
    @Mock EventRepository eventRepository;
    @Mock RegistrationRepository registrationRepository;
    @Mock EventService eventService;

    TicketBatchService service;
    User organizer = user(1, Role.ORGANIZER);
    Event event = event(10, organizer, Status.DRAFT);

    @BeforeEach
    void setUp() {
        service = new TicketBatchService(ticketBatchRepository, eventRepository, registrationRepository,
                eventService, CLOCK);
    }

    private BatchRequest request(int quantity) {
        return new BatchRequest("Lote", BigDecimal.TEN, quantity, 1, NOW.minusDays(1), NOW.plusDays(1));
    }

    @Test
    void createStartsWithAllSeatsAvailable() {
        when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
        when(ticketBatchRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var response = service.create(10L, request(50), organizer);

        assertThat(response.totAvailable()).isEqualTo(50);
        assertThat(response.onSale()).isFalse(); // evento ainda em rascunho
    }

    @Test
    void createRejectsNonOwner() {
        when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
        assertThatThrownBy(() -> service.create(10L, request(50), user(2, Role.ORGANIZER)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void createRejectsCanceledEvent() {
        event.setStatus(Status.CANCELED);
        when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
        assertThatThrownBy(() -> service.create(10L, request(50), organizer))
                .isInstanceOf(InvalidTransitionException.class);
    }

    @Test
    void updateKeepsSoldSeatsAndRecalculatesAvailability() {
        TicketBatch batch = batch(20, event, 10, 4); // 6 vendidas
        when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
        when(ticketBatchRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(batch));
        when(ticketBatchRepository.save(batch)).thenReturn(batch);

        var response = service.update(10L, 20L, request(8), organizer);

        assertThat(response.totQuantity()).isEqualTo(8);
        assertThat(response.totAvailable()).isEqualTo(2);
    }

    @Test
    void updateCannotGoBelowSoldSeats() {
        when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
        when(ticketBatchRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(batch(20, event, 10, 4)));
        assertThatThrownBy(() -> service.update(10L, 20L, request(5), organizer))
                .isInstanceOf(InvalidBatchException.class);
    }

    @Test
    void deleteRejectsBatchWithRegistrations() {
        TicketBatch batch = batch(20, event, 10, 9);
        when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
        when(ticketBatchRepository.findById(20L)).thenReturn(Optional.of(batch));
        when(registrationRepository.existsByBatch_Id(20L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(10L, 20L, organizer)).isInstanceOf(InvalidTransitionException.class);
        verify(ticketBatchRepository, never()).delete(any());
    }
}
