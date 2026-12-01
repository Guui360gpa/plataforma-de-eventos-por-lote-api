package com.contatodireto.eventflow.controller;

import com.contatodireto.eventflow.dto.BatchRequest;
import com.contatodireto.eventflow.dto.BatchResponse;
import com.contatodireto.eventflow.security.UserPrincipal;
import com.contatodireto.eventflow.service.TicketBatchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/events/{eventId}/batches")
@RequiredArgsConstructor
public class TicketBatchController {

    private final TicketBatchService ticketBatchService;
    private final Clock clock;

    @GetMapping
    public List<BatchResponse> list(@PathVariable Long eventId) {
        return ticketBatchService.list(eventId);
    }

    @PostMapping
    public ResponseEntity<BatchResponse> create(@PathVariable Long eventId,
                                                @Valid @RequestBody BatchRequest request,
                                                @AuthenticationPrincipal UserPrincipal principal) {
        var batch = ticketBatchService.create(eventId, request, principal.getUser());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BatchResponse.from(batch, batch.getEvent(), LocalDateTime.now(clock)));
    }
}
