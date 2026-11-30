package com.contatodireto.eventflow.repository;

import com.contatodireto.eventflow.model.Event;
import com.contatodireto.eventflow.model.TicketBatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TicketBatchRepository extends JpaRepository<TicketBatch, Long> {

    List<TicketBatch> findByEventOrderByBatchOrderAsc(Event event);

    boolean existsByEventAndBatchOrder(Event event, Integer batchOrder);

    Optional<TicketBatch> findFirstByEventAndTotAvailableGreaterThanAndSaleStartLessThanEqualAndSaleEndGreaterThanEqualOrderByBatchOrderAsc(
            Event event,
            Integer totAvailable,
            LocalDateTime saleStart,
            LocalDateTime saleEnd);
}
