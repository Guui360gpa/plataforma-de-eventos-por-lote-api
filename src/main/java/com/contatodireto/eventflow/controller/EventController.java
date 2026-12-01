package com.contatodireto.eventflow.controller;

import com.contatodireto.eventflow.dto.EventRequest;
import com.contatodireto.eventflow.dto.EventResponse;
import com.contatodireto.eventflow.security.UserPrincipal;
import com.contatodireto.eventflow.service.EventService;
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
@RequestMapping("/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    @GetMapping
    public List<EventResponse> list() {
        return eventService.listPublished().stream().map(EventResponse::from).toList();
    }

    @GetMapping("/mine")
    public List<EventResponse> mine(@AuthenticationPrincipal UserPrincipal principal) {
        return eventService.listByOrganizer(principal.getUser()).stream().map(EventResponse::from).toList();
    }

    @GetMapping("/{id}")
    public EventResponse get(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        return EventResponse.from(eventService.getVisible(id, principal == null ? null : principal.getUser()));
    }

    @PostMapping
    public ResponseEntity<EventResponse> create(@Valid @RequestBody EventRequest request,
                                                @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(EventResponse.from(eventService.createEvent(request, principal.getUser())));
    }

    @PutMapping("/{id}")
    public EventResponse update(@PathVariable Long id,
                                @Valid @RequestBody EventRequest request,
                                @AuthenticationPrincipal UserPrincipal principal) {
        return EventResponse.from(eventService.updateEvent(id, request, principal.getUser()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        eventService.deleteEvent(id, principal.getUser());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/publish")
    public EventResponse publish(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        return EventResponse.from(eventService.publishEvent(id, principal.getUser()));
    }
}
