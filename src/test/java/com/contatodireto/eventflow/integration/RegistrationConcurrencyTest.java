package com.contatodireto.eventflow.integration;

import com.contatodireto.eventflow.Enum.RegistrationStatus;
import com.contatodireto.eventflow.Enum.Role;
import com.contatodireto.eventflow.Enum.Status;
import com.contatodireto.eventflow.exception.SoldOutException;
import com.contatodireto.eventflow.model.Event;
import com.contatodireto.eventflow.model.TicketBatch;
import com.contatodireto.eventflow.model.User;
import com.contatodireto.eventflow.service.RegistrationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class RegistrationConcurrencyTest extends IntegrationTestSupport {

    private static final int THREADS = 20;

    @Autowired
    private RegistrationService registrationService;

    @Test
    void onlyOneParticipantGetsTheLastSeat() throws Exception {
        User organizer = createUser("org@test.dev", Role.ORGANIZER);
        Event event = createEvent(organizer, Status.PUBLISHED);
        TicketBatch batch = createBatch(event, 1, 1);
        List<User> participants = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            participants.add(createUser("p" + i + "@test.dev", Role.PARTICIPANT));
        }

        AtomicInteger success = new AtomicInteger();
        AtomicInteger soldOut = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        List<Future<?>> futures = new ArrayList<>();
        for (User participant : participants) {
            futures.add(pool.submit(() -> {
                start.await();
                try {
                    registrationService.register(event.getId(), participant);
                    success.incrementAndGet();
                } catch (SoldOutException e) {
                    soldOut.incrementAndGet();
                }
                return null;
            }));
        }
        start.countDown();
        for (Future<?> future : futures) {
            future.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(success.get()).isEqualTo(1);
        assertThat(soldOut.get()).isEqualTo(THREADS - 1);
        assertThat(batchRepository.findById(batch.getId()).orElseThrow().getTotAvailable()).isZero();
        assertThat(registrationRepository.findByEventAndStatus(event, RegistrationStatus.CONFIRMED)).hasSize(1);
    }

    @Test
    void sameParticipantCannotRegisterTwiceConcurrently() throws Exception {
        User organizer = createUser("org@test.dev", Role.ORGANIZER);
        Event event = createEvent(organizer, Status.PUBLISHED);
        createBatch(event, 10, 1);
        User participant = createUser("p@test.dev", Role.PARTICIPANT);

        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(5);
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            futures.add(pool.submit(() -> {
                start.await();
                try {
                    registrationService.register(event.getId(), participant);
                } catch (RuntimeException ignored) {
                    // as demais tentativas devem cair na checagem de duplicidade
                }
                return null;
            }));
        }
        start.countDown();
        for (Future<?> future : futures) {
            future.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(registrationRepository.findByEventAndStatus(event, RegistrationStatus.CONFIRMED)).hasSize(1);
    }
}
