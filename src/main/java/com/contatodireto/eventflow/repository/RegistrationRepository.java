package com.contatodireto.eventflow.repository;

import com.contatodireto.eventflow.Enum.RegistrationStatus;
import com.contatodireto.eventflow.model.Event;
import com.contatodireto.eventflow.model.Registration;
import com.contatodireto.eventflow.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    boolean existsByParticipantAndEventAndStatus(User participant, Event event, RegistrationStatus status);

    boolean existsByEventAndStatus(Event event, RegistrationStatus status);

    List<Registration> findByParticipantOrderByCreatedAtDesc(User participant);

    List<Registration> findByEventAndStatus(Event event, RegistrationStatus status);

    long countByBatch_IdAndStatus(Long batchId, RegistrationStatus status);

    boolean existsByBatch_Id(Long batchId);
}
