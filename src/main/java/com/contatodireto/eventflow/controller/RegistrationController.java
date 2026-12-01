package com.contatodireto.eventflow.controller;

import com.contatodireto.eventflow.dto.RegistrationResponse;
import com.contatodireto.eventflow.security.UserPrincipal;
import com.contatodireto.eventflow.service.RegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class RegistrationController {

    private final RegistrationService registrationService;

    @PostMapping("/events/{eventId}/registrations")
    public ResponseEntity<RegistrationResponse> register(@PathVariable Long eventId,
                                                         @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(registrationService.register(eventId, principal.getUser()));
    }

    @GetMapping("/users/me/registrations")
    public List<RegistrationResponse> mine(@AuthenticationPrincipal UserPrincipal principal) {
        return registrationService.listMine(principal.getUser());
    }

    @DeleteMapping("/registrations/{id}")
    public ResponseEntity<Void> cancel(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        registrationService.cancel(id, principal.getUser());
        return ResponseEntity.noContent().build();
    }
}
