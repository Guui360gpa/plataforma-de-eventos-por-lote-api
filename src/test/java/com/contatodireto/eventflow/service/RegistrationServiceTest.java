package com.contatodireto.eventflow.service;

import com.contatodireto.eventflow.Enum.RegistrationStatus;
import com.contatodireto.eventflow.Enum.Role;
import com.contatodireto.eventflow.Enum.Status;
import com.contatodireto.eventflow.exception.DuplicateRegistrationException;
import com.contatodireto.eventflow.exception.ForbiddenException;
import com.contatodireto.eventflow.exception.InvalidTransitionException;
import com.contatodireto.eventflow.exception.SoldOutException;
import com.contatodireto.eventflow.model.Event;
import com.contatodireto.eventflow.model.Registration;
import com.contatodireto.eventflow.model.TicketBatch;
import com.contatodireto.eventflow.model.User;
import com.contatodireto.eventflow.repository.EventRepository;
import com.contatodireto.eventflow.repository.RegistrationRepository;
import com.contatodireto.eventflow.repository.TicketBatchRepository;
import com.contatodireto.eventflow.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static com.contatodireto.eventflow.service.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {

    @Mock EventRepository eventRepository;
    @Mock RegistrationRepository registrationRepository;
    @Mock TicketBatchRepository ticketBatchRepository;
    @Mock UserRepository userRepository;
    @Mock EntityManager entityManager;

    RegistrationService service;
    User organizer = user(1, Role.ORGANIZER);
    User participant = user(2, Role.PARTICIPANT);

    @BeforeEach
    void setUp() {
        service = new RegistrationService(eventRepository, registrationRepository, ticketBatchRepository,
                userRepository, entityManager, CLOCK);
    }

    @Test
    void registerConsumesOneSeatFromTheFirstAvailableBatch() {
        Event event = event(10, organizer, Status.PUBLISHED);
        TicketBatch batch = batch(20, event, 5, 5);
        when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(event));
        when(userRepository.getReferenceById(2L)).thenReturn(participant);
        when(ticketBatchRepository.findFirstAvailableForUpdate(event, NOW)).thenReturn(Optional.of(batch));
        when(registrationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var response = service.register(10L, participant);

        assertThat(batch.getTotAvailable()).isEqualTo(4);
        assertThat(response.status()).isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(response.batchId()).isEqualTo(20L);
        verify(ticketBatchRepository).save(batch);
    }

    @Test
    void registerRejectsNonParticipant() {
        assertThatThrownBy(() -> service.register(10L, organizer)).isInstanceOf(ForbiddenException.class);
        verify(eventRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void registerRejectsUnpublishedEvent() {
        when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(event(10, organizer, Status.DRAFT)));
        assertThatThrownBy(() -> service.register(10L, participant)).isInstanceOf(InvalidTransitionException.class);
    }

    @Test
    void registerRejectsDuplicate() {
        Event event = event(10, organizer, Status.PUBLISHED);
        when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(event));
        when(userRepository.getReferenceById(2L)).thenReturn(participant);
        when(registrationRepository.existsByParticipantAndEventAndStatus(participant, event, RegistrationStatus.CONFIRMED))
                .thenReturn(true);
        assertThatThrownBy(() -> service.register(10L, participant)).isInstanceOf(DuplicateRegistrationException.class);
    }

    @Test
    void registerFailsWhenSoldOut() {
        Event event = event(10, organizer, Status.PUBLISHED);
        when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(event));
        when(userRepository.getReferenceById(2L)).thenReturn(participant);
        when(ticketBatchRepository.findFirstAvailableForUpdate(event, NOW)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.register(10L, participant)).isInstanceOf(SoldOutException.class);
    }

    @Test
    void cancelReleasesTheSeatWithLock() {
        Registration registration = registration(participant);
        when(registrationRepository.findById(30L)).thenReturn(Optional.of(registration));

        service.cancel(30L, participant);

        assertThat(registration.getStatus()).isEqualTo(RegistrationStatus.CANCELED);
        assertThat(registration.getBatch().getTotAvailable()).isEqualTo(5);
        verify(entityManager).refresh(registration.getBatch(), LockModeType.PESSIMISTIC_WRITE);
        verify(registrationRepository).save(registration);
    }

    @Test
    void cancelRejectsOtherParticipant() {
        when(registrationRepository.findById(30L)).thenReturn(Optional.of(registration(participant)));
        assertThatThrownBy(() -> service.cancel(30L, user(3, Role.PARTICIPANT)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void adminCanCancelAnyRegistration() {
        Registration registration = registration(participant);
        when(registrationRepository.findById(30L)).thenReturn(Optional.of(registration));
        service.cancel(30L, user(9, Role.ADMIN));
        assertThat(registration.getStatus()).isEqualTo(RegistrationStatus.CANCELED);
    }

    @Test
    void cancelRejectsAfterEventStart() {
        Registration registration = registration(participant);
        registration.getEvent().setStartDate(NOW.minusHours(1));
        when(registrationRepository.findById(30L)).thenReturn(Optional.of(registration));
        assertThatThrownBy(() -> service.cancel(30L, participant)).isInstanceOf(InvalidTransitionException.class);
    }

    private Registration registration(User owner) {
        Event event = event(10, organizer, Status.PUBLISHED);
        Registration registration = new Registration();
        registration.setId(30L);
        registration.setParticipant(owner);
        registration.setEvent(event);
        registration.setBatch(batch(20, event, 5, 4));
        registration.setStatus(RegistrationStatus.CONFIRMED);
        registration.setCreatedAt(NOW);
        return registration;
    }
}
