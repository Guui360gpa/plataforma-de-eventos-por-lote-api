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
import com.contatodireto.eventflow.model.TicketBatch;
import com.contatodireto.eventflow.model.User;
import com.contatodireto.eventflow.repository.EventRepository;
import com.contatodireto.eventflow.repository.RegistrationRepository;
import com.contatodireto.eventflow.repository.TicketBatchRepository;
import com.contatodireto.eventflow.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final TicketBatchRepository ticketBatchRepository;
    private final UserRepository userRepository;
    private final EntityManager entityManager;
    private final Clock clock;

    /**
     * O lock pessimista no evento serializa as inscrições de um mesmo evento: a checagem de
     * duplicidade e a escolha do lote acontecem com o evento travado, e o lote escolhido também
     * é travado, porque o cancelamento devolve vagas travando só o lote.
     */
    @Transactional
    public RegistrationResponse register(Long eventId, User participant) {
        if (participant.getRole() != Role.PARTICIPANT) {
            throw new ForbiddenException("Only a participant can register for an event.");
        }
        Event event = eventRepository.findByIdForUpdate(eventId)
                .orElseThrow(() -> new EventNotFoundException("Event not found."));
        if (event.getStatus() != Status.PUBLISHED) {
            throw new InvalidTransitionException("Event is not open for registration.");
        }
        User managedParticipant = userRepository.getReferenceById(participant.getId());
        if (registrationRepository.existsByParticipantAndEventAndStatus(
                managedParticipant, event, RegistrationStatus.CONFIRMED)) {
            throw new DuplicateRegistrationException(
                    "Participant already has a confirmed registration for this event.");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        TicketBatch batch = ticketBatchRepository.findFirstAvailableForUpdate(event, now)
                .orElseThrow(() -> new SoldOutException("vagas esgotadas"));
        batch.consumeOne();
        ticketBatchRepository.save(batch);

        Registration registration = new Registration();
        registration.setParticipant(managedParticipant);
        registration.setBatch(batch);
        registration.setEvent(event);
        registration.setStatus(RegistrationStatus.CONFIRMED);
        registration.setCreatedAt(now);
        return RegistrationResponse.from(registrationRepository.save(registration));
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
        registrationRepository.findByEventAndStatus(event, RegistrationStatus.CONFIRMED)
                .forEach(this::release);
    }

    private void release(Registration registration) {
        TicketBatch batch = registration.getBatch();
        // Relê o lote travado: o estado carregado junto com a inscrição pode estar desatualizado.
        entityManager.refresh(batch, LockModeType.PESSIMISTIC_WRITE);
        batch.releaseOne();
        ticketBatchRepository.saveAndFlush(batch);
        registration.setStatus(RegistrationStatus.CANCELED);
        registrationRepository.save(registration);
    }
}
