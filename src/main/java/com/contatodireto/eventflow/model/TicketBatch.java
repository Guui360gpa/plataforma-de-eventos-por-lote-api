package com.contatodireto.eventflow.model;

import com.contatodireto.eventflow.exception.QuantityInvariantException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@NoArgsConstructor
@Getter
@Setter
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_batch_event_order", columnNames = {"event_id", "batch_order"}))
public class TicketBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private BigDecimal price;

    @Column(nullable = false)
    private Integer totQuantity;

    @Column(nullable = false)
    private Integer totAvailable;

    @Column(name = "batch_order", nullable = false)
    private Integer batchOrder;

    @Column(nullable = false)
    private LocalDateTime saleStart;

    @Column(nullable = false)
    private LocalDateTime saleEnd;

    @Version
    private Long version;

    public void consumeOne() {
        changeAvailable(-1);
    }

    public void releaseOne() {
        changeAvailable(1);
    }

    private void changeAvailable(int delta) {
        int next = totAvailable + delta;
        if (next < 0 || next > totQuantity) {
            throw new QuantityInvariantException("Available quantity is outside the batch limits.");
        }
        totAvailable = next;
    }
}
