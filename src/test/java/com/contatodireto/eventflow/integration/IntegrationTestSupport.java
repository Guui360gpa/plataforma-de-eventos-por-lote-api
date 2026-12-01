package com.contatodireto.eventflow.integration;

import com.contatodireto.eventflow.Enum.Role;
import com.contatodireto.eventflow.Enum.Status;
import com.contatodireto.eventflow.TestcontainersConfiguration;
import com.contatodireto.eventflow.model.Event;
import com.contatodireto.eventflow.model.TicketBatch;
import com.contatodireto.eventflow.model.User;
import com.contatodireto.eventflow.repository.EventRepository;
import com.contatodireto.eventflow.repository.RefreshTokenRepository;
import com.contatodireto.eventflow.repository.RegistrationRepository;
import com.contatodireto.eventflow.repository.TicketBatchRepository;
import com.contatodireto.eventflow.repository.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Base dos testes de integração: um único contexto Spring e um único Postgres para todas as classes. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public abstract class IntegrationTestSupport {

    protected static final String PASSWORD = "senha-forte-123";

    @Autowired protected MockMvc mockMvc;
    @Autowired protected UserRepository userRepository;
    @Autowired protected EventRepository eventRepository;
    @Autowired protected TicketBatchRepository batchRepository;
    @Autowired protected RegistrationRepository registrationRepository;
    @Autowired protected RefreshTokenRepository refreshTokenRepository;
    @Autowired protected PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDatabase() {
        registrationRepository.deleteAllInBatch();
        batchRepository.deleteAllInBatch();
        eventRepository.deleteAllInBatch();
        refreshTokenRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    protected User createUser(String email, Role role) {
        User user = new User();
        user.setName(email);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(PASSWORD));
        user.setRole(role);
        user.setBanned(false);
        return userRepository.save(user);
    }

    protected Event createEvent(User organizer, Status status) {
        Event event = new Event();
        event.setOrganizer(organizer);
        event.setTitle("Evento");
        event.setDescription("Descrição");
        event.setLocal("Auditório");
        event.setStartDate(LocalDateTime.now().plusDays(10));
        event.setEndDate(LocalDateTime.now().plusDays(11));
        event.setStatus(status);
        return eventRepository.save(event);
    }

    protected TicketBatch createBatch(Event event, int quantity, int order) {
        TicketBatch batch = new TicketBatch();
        batch.setEvent(event);
        batch.setName("Lote " + order);
        batch.setPrice(BigDecimal.TEN);
        batch.setTotQuantity(quantity);
        batch.setTotAvailable(quantity);
        batch.setBatchOrder(order);
        batch.setSaleStart(LocalDateTime.now().minusDays(1));
        batch.setSaleEnd(LocalDateTime.now().plusDays(5));
        return batchRepository.save(batch);
    }

    /** Faz login pela API e devolve o header Authorization pronto. */
    protected String bearer(User user) throws Exception {
        String body = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(user.getEmail(), PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(body, "$.accessToken");
    }
}
