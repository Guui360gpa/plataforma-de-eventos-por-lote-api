package com.contatodireto.eventflow.integration;

import com.contatodireto.eventflow.Enum.Role;
import com.contatodireto.eventflow.Enum.Status;
import com.contatodireto.eventflow.model.Event;
import com.contatodireto.eventflow.model.TicketBatch;
import com.contatodireto.eventflow.model.User;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Fluxo completo pelos controllers: organizador cria e publica, participante se inscreve e cancela, admin modera. */
class EventFlowControllerTest extends IntegrationTestSupport {

    User organizer;
    User participant;
    String organizerToken;
    String participantToken;

    @BeforeEach
    void setUpUsers() throws Exception {
        organizer = createUser("org@test.dev", Role.ORGANIZER);
        participant = createUser("p@test.dev", Role.PARTICIPANT);
        organizerToken = bearer(organizer);
        participantToken = bearer(participant);
    }

    @Test
    void organizerCreatesPublishesAndParticipantRegistersAndCancels() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(10).withNano(0);
        String eventJson = mockMvc.perform(post("/events").header("Authorization", organizerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Conf","description":"Desc","local":"SP",
                                 "dateStart":"%s","dateEnd":"%s"}""".formatted(start, start.plusHours(8))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn().getResponse().getContentAsString();
        Integer eventId = JsonPath.read(eventJson, "$.id");

        mockMvc.perform(post("/events/{id}/batches", eventId).header("Authorization", organizerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Lote 1","price":50.00,"totQuantity":2,"batchOrder":1,
                                 "saleStart":"%s","saleEnd":"%s"}""".formatted(start.minusDays(20), start)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totAvailable").value(2));

        // rascunho não aparece para o público nem os lotes dele
        mockMvc.perform(get("/events")).andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get("/events/{id}/batches", eventId)).andExpect(status().isNotFound());
        mockMvc.perform(get("/events/mine").header("Authorization", organizerToken))
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(post("/events/{id}/publish", eventId).header("Authorization", organizerToken))
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        String regJson = mockMvc.perform(post("/events/{id}/registrations", eventId)
                        .header("Authorization", participantToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventTitle").value("Conf"))
                .andExpect(jsonPath("$.batchName").value("Lote 1"))
                .andReturn().getResponse().getContentAsString();
        Integer registrationId = JsonPath.read(regJson, "$.id");

        mockMvc.perform(get("/events/{id}/batches", eventId)).andExpect(jsonPath("$[0].totAvailable").value(1));
        mockMvc.perform(post("/events/{id}/registrations", eventId).header("Authorization", participantToken))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/registrations/{id}", registrationId).header("Authorization", participantToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/users/me/registrations").header("Authorization", participantToken))
                .andExpect(jsonPath("$[0].status").value("CANCELED"));
        mockMvc.perform(get("/events/{id}/batches", eventId)).andExpect(jsonPath("$[0].totAvailable").value(2));
    }

    @Test
    void participantCannotManageEvents() throws Exception {
        Event event = createEvent(organizer, Status.DRAFT);
        mockMvc.perform(post("/events").header("Authorization", participantToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/events/{id}/publish", event.getId()).header("Authorization", participantToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/users").header("Authorization", participantToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void organizerCannotTouchAnotherOrganizersEvent() throws Exception {
        Event event = createEvent(createUser("outro@test.dev", Role.ORGANIZER), Status.DRAFT);
        mockMvc.perform(post("/events/{id}/publish", event.getId()).header("Authorization", organizerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        mockMvc.perform(delete("/events/{id}", event.getId()).header("Authorization", organizerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void organizerUpdatesAndDeletesBatch() throws Exception {
        Event event = createEvent(organizer, Status.DRAFT);
        TicketBatch batch = createBatch(event, 5, 1);
        String body = """
                {"name":"Lote VIP","price":80,"totQuantity":3,"batchOrder":1,
                 "saleStart":"%s","saleEnd":"%s"}""".formatted(batch.getSaleStart(), batch.getSaleEnd());

        mockMvc.perform(put("/events/{e}/batches/{b}", event.getId(), batch.getId())
                        .header("Authorization", organizerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Lote VIP"))
                .andExpect(jsonPath("$.totAvailable").value(3));

        mockMvc.perform(delete("/events/{e}/batches/{b}", event.getId(), batch.getId())
                        .header("Authorization", organizerToken))
                .andExpect(status().isNoContent());
        assertThat(batchRepository.findById(batch.getId())).isEmpty();
    }

    @Test
    void cancelingEventCancelsRegistrationsAndReleasesSeats() throws Exception {
        Event event = createEvent(organizer, Status.PUBLISHED);
        TicketBatch batch = createBatch(event, 3, 1);
        mockMvc.perform(post("/events/{id}/registrations", event.getId()).header("Authorization", participantToken))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/events/{id}", event.getId()).header("Authorization", organizerToken))
                .andExpect(status().isNoContent());

        assertThat(batchRepository.findById(batch.getId()).orElseThrow().getTotAvailable()).isEqualTo(3);
        mockMvc.perform(get("/users/me/registrations").header("Authorization", participantToken))
                .andExpect(jsonPath("$[0].status").value("CANCELED"));
    }

    @Test
    void adminListsAndBansUsers() throws Exception {
        String adminToken = bearer(createUser("admin@test.dev", Role.ADMIN));
        mockMvc.perform(get("/admin/users").header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        mockMvc.perform(put("/admin/users/{id}/ban", participant.getId()).header("Authorization", adminToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/users/me/registrations").header("Authorization", participantToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unknownIdsAnswerWithApiError() throws Exception {
        mockMvc.perform(get("/events/999999")).andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
        mockMvc.perform(get("/events/abc")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
    }
}
