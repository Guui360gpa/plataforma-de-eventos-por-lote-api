package com.contatodireto.eventflow.service;

import com.contatodireto.eventflow.Enum.Role;
import com.contatodireto.eventflow.Enum.Status;
import com.contatodireto.eventflow.model.Event;
import com.contatodireto.eventflow.model.TicketBatch;
import com.contatodireto.eventflow.model.User;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** Objetos de apoio dos testes unitários, com relógio fixo. */
final class Fixtures {

    static final Clock CLOCK = Clock.fixed(Instant.parse("2027-01-01T12:00:00Z"), ZoneOffset.UTC);
    static final LocalDateTime NOW = LocalDateTime.now(CLOCK);

    private Fixtures() {
    }

    static User user(long id, Role role) {
        User user = new User();
        user.setId(id);
        user.setName("user" + id);
        user.setEmail("user" + id + "@test.dev");
        user.setRole(role);
        return user;
    }

    static Event event(long id, User organizer, Status status) {
        Event event = new Event();
        event.setId(id);
        event.setOrganizer(organizer);
        event.setTitle("Evento");
        event.setDescription("Descrição");
        event.setLocal("Local");
        event.setStartDate(NOW.plusDays(10));
        event.setEndDate(NOW.plusDays(11));
        event.setStatus(status);
        return event;
    }

    static TicketBatch batch(long id, Event event, int quantity, int available) {
        TicketBatch batch = new TicketBatch();
        batch.setId(id);
        batch.setEvent(event);
        batch.setName("Lote");
        batch.setPrice(BigDecimal.TEN);
        batch.setTotQuantity(quantity);
        batch.setTotAvailable(available);
        batch.setBatchOrder(1);
        batch.setSaleStart(NOW.minusDays(1));
        batch.setSaleEnd(NOW.plusDays(1));
        return batch;
    }
}
