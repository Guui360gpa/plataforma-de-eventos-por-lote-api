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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final RegistrationRepository registrationRepository;
    private final RegistrationService registrationService;

    @Transactional
    public Event createEvent(EventRequest request, User organizer) {
        if (organizer.getRole() != Role.ORGANIZER) {
            throw new ForbiddenException("Only an organizer can create an event.");
        }
        validateDates(request.dateStart(), request.dateEnd());
        Event event = new Event();
        event.setTitle(request.title());
        event.setLocal(request.local());
        event.setDescription(request.description());
        event.setStartDate(request.dateStart());
        event.setEndDate(request.dateEnd());
        event.setStatus(Status.DRAFT);
        User managedOrganizer = userRepository.findById(organizer.getId())
                .orElseThrow(() -> new ForbiddenException("Only an organizer can create an event."));
        event.setOrganizer(managedOrganizer);
        return eventRepository.save(event);
    }

    @Transactional(readOnly = true)
    public List<Event> listPublished() {
        return eventRepository.findByStatus(Status.PUBLISHED);
    }

    @Transactional(readOnly = true)
    public List<Event> listByOrganizer(User organizer) {
        return eventRepository.findByOrganizer_IdOrderByStartDateDesc(organizer.getId());
    }

    @Transactional(readOnly = true)
    public Event getById(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new EventNotFoundException("Event not found."));
    }

    @Transactional(readOnly = true)
    public Event getVisible(Long id, User current) {
        Event event = getById(id);
        if (event.getStatus() == Status.PUBLISHED) {
            return event;
        }
        if (current != null && event.getOrganizer().getId().equals(current.getId())) {
            return event;
        }
        throw new EventNotFoundException("Event not found.");
    }

    @Transactional
    public Event updateEvent(Long id, EventRequest request, User user) {
        Event event = getById(id);
        validarDono(event, user);
        validateDates(request.dateStart(), request.dateEnd());

        boolean datesChanged = !event.getStartDate().equals(request.dateStart())
                || !event.getEndDate().equals(request.dateEnd());
        boolean confirmed = registrationRepository.existsByEventAndStatus(event, RegistrationStatus.CONFIRMED);
        if (confirmed) {
            if (datesChanged) {
                throw new InvalidEventDateException("Event dates cannot change while confirmed registrations exist.");
            }
            event.setDescription(request.description());
            event.setLocal(request.local());
        } else {
            event.setTitle(request.title());
            event.setDescription(request.description());
            event.setLocal(request.local());
            event.setStartDate(request.dateStart());
            event.setEndDate(request.dateEnd());
        }
        return eventRepository.save(event);
    }

    @Transactional
    public void deleteEvent(Long id, User user) {
        Event event = getById(id);
        validarDono(event, user);
        if (event.getStatus() == Status.CANCELED) {
            throw new InvalidTransitionException("Event is already canceled.");
        }
        event.setStatus(Status.CANCELED);
        eventRepository.save(event);
        registrationService.cancelConfirmedForEvent(event);
    }

    @Transactional
    public Event publishEvent(Long id, User user) {
        Event event = getById(id);
        validarDono(event, user);
        if (event.getStatus() != Status.DRAFT) {
            throw new InvalidTransitionException("Event cannot be published from the current status.");
        }
        event.setStatus(Status.PUBLISHED);
        return eventRepository.save(event);
    }

    private void validarDono(Event event, User user) {
        if (!event.getOrganizer().getId().equals(user.getId())) {
            throw new ForbiddenException("You are not allowed to perform this operation.");
        }
    }

    private void validateDates(LocalDateTime start, LocalDateTime end) {
        if (!end.isAfter(start)) {
            throw new InvalidEventDateException("endDate must be after startDate.");
        }
    }
}
