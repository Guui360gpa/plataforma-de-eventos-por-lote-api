package com.contatodireto.eventflow.service;

import com.contatodireto.eventflow.Enum.RegistrationStatus;
import com.contatodireto.eventflow.Enum.Role;
import com.contatodireto.eventflow.Enum.Status;
import com.contatodireto.eventflow.dto.RegistrationResponse;
import com.contatodireto.eventflow.exception.DuplicateRegistrationException;
import com.contatodireto.eventflow.exception.EventNotFoundException;
import com.contatodireto.eventflow.exception.ForbiddenException;
import com.contatodireto.eventflow.exception.InvalidTransitionException;
import com.contatodireto.eventflow.exception.RegistrationNotFoundException;
import com.contatodireto.eventflow.exception.SoldOutException;
import com.contatodireto.eventflow.model.Event;
import com.contatodireto.eventflow.model.Registration;
import com.contatodireto.eventflow.model.User;
import com.contatodireto.eventflow.repository.EventRepository;
import com.contatodireto.eventflow.repository.RegistrationRepository;
import com.contatodireto.eventflow.repository.TicketBatchRepository;
import jakarta.persistence.OptimisticLockException;
import lombok.RequiredArgsConstructor;
import org.hibernate.StaleObjectStateException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    static final int MAX_ATTEMPTS = 5;

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final TicketBatchRepository ticketBatchRepository;
    private final RegistrationTransaction registrationTransaction;
    private final Clock clock;

    public RegistrationResponse register(Long eventId, User participant) {
        if (participant.getRole() != Role.PARTICIPANT) {
            throw new ForbiddenException("Only a participant can register for an event.");
        }
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException("Event not found."));
        if (event.getStatus() != Status.PUBLISHED) {
            throw new InvalidTransitionException("Event is not open for registration.");
        }
        if (registrationRepository.existsByParticipantAndEventAndStatus(
                participant, event, RegistrationStatus.CONFIRMED)) {
            throw new DuplicateRegistrationException(
                    "Participant already has a confirmed registration for this event.");
        }

        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            try {
                return RegistrationResponse.from(registrationTransaction.tryConsume(eventId, participant.getId()));
            } catch (RuntimeException exception) {
                if (!isOptimisticLock(exception)) {
                    throw exception;
                }
            }
        }
        throw new SoldOutException("vagas esgotadas");
    }

    @Transactional(readOnly = true)
    public List<RegistrationResponse> listMine(User participant) {
        return registrationRepository.findByParticipantOrderByCreatedAtDesc(participant).stream()
                .map(RegistrationResponse::from)
                .toList();
    }

    @Transactional
    public void cancel(Long registrationId, User actor) {
        Registration registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new RegistrationNotFoundException("Registration not found."));
        boolean owner = registration.getParticipant().getId().equals(actor.getId());
        if (!owner && actor.getRole() != Role.ADMIN) {
            throw new ForbiddenException("You are not allowed to perform this operation.");
        }
        if (registration.getStatus() != RegistrationStatus.CONFIRMED) {
            throw new InvalidTransitionException("Registration is already canceled.");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (!now.isBefore(registration.getEvent().getStartDate())) {
            throw new InvalidTransitionException("Registration can only be canceled before the event starts.");
        }
        release(registration);
    }

    @Transactional
    public void cancelConfirmedForEvent(Event event) {
        List<Registration> confirmed = registrationRepository.findByEventAndStatus(
                event, RegistrationStatus.CONFIRMED);
        confirmed.forEach(this::release);
    }

    private void release(Registration registration) {
        registration.setStatus(RegistrationStatus.CANCELED);
        registration.getBatch().releaseOne();
        ticketBatchRepository.save(registration.getBatch());
        registrationRepository.save(registration);
    }

    private boolean isOptimisticLock(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof OptimisticLockingFailureException
                    || current instanceof OptimisticLockException
                    || current instanceof StaleObjectStateException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
