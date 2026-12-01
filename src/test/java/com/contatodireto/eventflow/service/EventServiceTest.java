package com.contatodireto.eventflow.service;

import com.contatodireto.eventflow.Enum.RegistrationStatus;
import com.contatodireto.eventflow.Enum.Role;
import com.contatodireto.eventflow.Enum.Status;
import com.contatodireto.eventflow.dto.EventRequest;
import com.contatodireto.eventflow.exception.EventNotFoundException;
import com.contatodireto.eventflow.exception.ForbiddenException;
import com.contatodireto.eventflow.exception.InvalidEventDateException;
import com.contatodireto.eventflow.exception.InvalidTransitionException;
import com.contatodireto.eventflow.model.Event;
import com.contatodireto.eventflow.model.User;
import com.contatodireto.eventflow.repository.EventRepository;
import com.contatodireto.eventflow.repository.RegistrationRepository;
import com.contatodireto.eventflow.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static com.contatodireto.eventflow.service.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock EventRepository eventRepository;
    @Mock UserRepository userRepository;
    @Mock RegistrationRepository registrationRepository;
    @Mock RegistrationService registrationService;
    @InjectMocks EventService service;

    User organizer = user(1, Role.ORGANIZER);
    User otherOrganizer = user(2, Role.ORGANIZER);

    private EventRequest request(int startInDays, int endInDays) {
        return new EventRequest("Novo", "Desc", "Local", NOW.plusDays(startInDays), NOW.plusDays(endInDays));
    }

    @Test
    void createStartsAsDraftAndBelongsToTheOrganizer() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(organizer));
        when(eventRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Event event = service.createEvent(request(1, 2), organizer);

        assertThat(event.getStatus()).isEqualTo(Status.DRAFT);
        assertThat(event.getOrganizer()).isSameAs(organizer);
    }

    @Test
    void createRejectsParticipant() {
        assertThatThrownBy(() -> service.createEvent(request(1, 2), user(3, Role.PARTICIPANT)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void createRejectsEndBeforeStart() {
        assertThatThrownBy(() -> service.createEvent(request(2, 1), organizer))
                .isInstanceOf(InvalidEventDateException.class);
    }

    @Test
    void updateRejectsNonOwner() {
        when(eventRepository.findById(10L)).thenReturn(Optional.of(event(10, organizer, Status.DRAFT)));
        assertThatThrownBy(() -> service.updateEvent(10L, request(1, 2), otherOrganizer))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void updateCannotMoveDatesWithConfirmedRegistrations() {
        Event event = event(10, organizer, Status.PUBLISHED);
        when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
        when(registrationRepository.existsByEventAndStatus(event, RegistrationStatus.CONFIRMED)).thenReturn(true);
        assertThatThrownBy(() -> service.updateEvent(10L, request(1, 2), organizer))
                .isInstanceOf(InvalidEventDateException.class);
    }

    @Test
    void publishOnlyFromDraft() {
        Event event = event(10, organizer, Status.DRAFT);
        when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
        when(eventRepository.save(event)).thenReturn(event);

        assertThat(service.publishEvent(10L, organizer).getStatus()).isEqualTo(Status.PUBLISHED);
        assertThatThrownBy(() -> service.publishEvent(10L, organizer)).isInstanceOf(InvalidTransitionException.class);
    }

    @Test
    void deleteCancelsEventAndItsRegistrations() {
        Event event = event(10, organizer, Status.PUBLISHED);
        when(eventRepository.findById(10L)).thenReturn(Optional.of(event));

        service.deleteEvent(10L, organizer);

        assertThat(event.getStatus()).isEqualTo(Status.CANCELED);
        verify(eventRepository).save(event);
        verify(registrationService).cancelConfirmedForEvent(event);
    }

    @Test
    void draftIsVisibleOnlyToItsOrganizer() {
        Event draft = event(10, organizer, Status.DRAFT);
        when(eventRepository.findById(10L)).thenReturn(Optional.of(draft));

        assertThat(service.getVisible(10L, organizer)).isSameAs(draft);
        assertThatThrownBy(() -> service.getVisible(10L, otherOrganizer)).isInstanceOf(EventNotFoundException.class);
        assertThatThrownBy(() -> service.getVisible(10L, null)).isInstanceOf(EventNotFoundException.class);
    }
}
