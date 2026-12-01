package com.contatodireto.eventflow.service;

import com.contatodireto.eventflow.Enum.RegistrationStatus;
import com.contatodireto.eventflow.Enum.Status;
import com.contatodireto.eventflow.exception.DuplicateRegistrationException;
import com.contatodireto.eventflow.exception.EventNotFoundException;
import com.contatodireto.eventflow.exception.InvalidTransitionException;
import com.contatodireto.eventflow.exception.SoldOutException;
import com.contatodireto.eventflow.exception.UserNotFoundException;
import com.contatodireto.eventflow.model.Event;
import com.contatodireto.eventflow.model.Registration;
import com.contatodireto.eventflow.model.TicketBatch;
import com.contatodireto.eventflow.model.User;
import com.contatodireto.eventflow.repository.EventRepository;
import com.contatodireto.eventflow.repository.RegistrationRepository;
import com.contatodireto.eventflow.repository.TicketBatchRepository;
import com.contatodireto.eventflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class RegistrationTransaction {

    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final TicketBatchRepository ticketBatchRepository;
    private final RegistrationRepository registrationRepository;
    private final Clock clock;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Registration tryConsume(Long eventId, Long participantId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException("Event not found."));
        if (event.getStatus() != Status.PUBLISHED) {
            throw new InvalidTransitionException("Event is not open for registration.");
        }
        User participant = userRepository.findById(participantId)
                .orElseThrow(() -> new UserNotFoundException("User not found."));
        if (registrationRepository.existsByParticipantAndEventAndStatus(
                participant, event, RegistrationStatus.CONFIRMED)) {
            throw new DuplicateRegistrationException(
                    "Participant already has a confirmed registration for this event.");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        TicketBatch batch = ticketBatchRepository
                .findFirstByEventAndTotAvailableGreaterThanAndSaleStartLessThanEqualAndSaleEndGreaterThanEqualOrderByBatchOrderAsc(
                        event, 0, now, now)
                .orElseThrow(() -> new SoldOutException("vagas esgotadas"));

        batch.consumeOne();
        ticketBatchRepository.saveAndFlush(batch);

        Registration registration = new Registration();
        registration.setParticipant(participant);
        registration.setBatch(batch);
        registration.setEvent(event);
        registration.setStatus(RegistrationStatus.CONFIRMED);
        registration.setCreatedAt(now);
        return registrationRepository.save(registration);
    }
}
