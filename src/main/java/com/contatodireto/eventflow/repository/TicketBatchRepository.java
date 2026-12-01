package com.contatodireto.eventflow.repository;

import com.contatodireto.eventflow.model.Event;
import com.contatodireto.eventflow.model.TicketBatch;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TicketBatchRepository extends JpaRepository<TicketBatch, Long> {

    List<TicketBatch> findByEventOrderByBatchOrderAsc(Event event);

    boolean existsByEventAndBatchOrder(Event event, Integer batchOrder);

    boolean existsByEventAndBatchOrderAndIdNot(Event event, Integer batchOrder, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from TicketBatch b where b.id = :id")
    Optional<TicketBatch> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select b from TicketBatch b
            where b.event = :event and b.totAvailable > 0
              and b.saleStart <= :now and b.saleEnd >= :now
            order by b.batchOrder asc
            limit 1""")
    Optional<TicketBatch> findFirstAvailableForUpdate(@Param("event") Event event, @Param("now") LocalDateTime now);

}
