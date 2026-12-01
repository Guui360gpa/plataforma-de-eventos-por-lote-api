package com.contatodireto.eventflow.controller;

import com.contatodireto.eventflow.dto.BatchRequest;
import com.contatodireto.eventflow.dto.BatchResponse;
import com.contatodireto.eventflow.security.UserPrincipal;
import com.contatodireto.eventflow.service.TicketBatchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/events/{eventId}/batches")
@RequiredArgsConstructor
public class TicketBatchController {

    private final TicketBatchService ticketBatchService;

    @GetMapping
    public List<BatchResponse> list(@PathVariable Long eventId, @AuthenticationPrincipal UserPrincipal principal) {
        return ticketBatchService.list(eventId, principal == null ? null : principal.getUser());
    }

    @PostMapping
    public ResponseEntity<BatchResponse> create(@PathVariable Long eventId,
                                                @Valid @RequestBody BatchRequest request,
                                                @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ticketBatchService.create(eventId, request, principal.getUser()));
    }

    @PutMapping("/{batchId}")
    public BatchResponse update(@PathVariable Long eventId,
                                @PathVariable Long batchId,
                                @Valid @RequestBody BatchRequest request,
                                @AuthenticationPrincipal UserPrincipal principal) {
        return ticketBatchService.update(eventId, batchId, request, principal.getUser());
    }

    @DeleteMapping("/{batchId}")
    public ResponseEntity<Void> delete(@PathVariable Long eventId,
                                       @PathVariable Long batchId,
                                       @AuthenticationPrincipal UserPrincipal principal) {
        ticketBatchService.delete(eventId, batchId, principal.getUser());
        return ResponseEntity.noContent().build();
    }
}
