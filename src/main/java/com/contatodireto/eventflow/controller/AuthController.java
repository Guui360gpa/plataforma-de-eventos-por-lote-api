package com.contatodireto.eventflow.controller;

import com.contatodireto.eventflow.dto.LoginRequest;
import com.contatodireto.eventflow.dto.RefreshTokenRequest;
import com.contatodireto.eventflow.dto.TokenResponse;
import com.contatodireto.eventflow.dto.UserRegisterDto;
import com.contatodireto.eventflow.dto.UserResponseDto;
import com.contatodireto.eventflow.security.UserPrincipal;
import com.contatodireto.eventflow.service.AuthService;
import com.contatodireto.eventflow.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<UserResponseDto> register(@Valid @RequestBody UserRegisterDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.register(dto));
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return authService.refresh(request.refreshToken());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal UserPrincipal principal,
                                       @Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(principal.getUser(), request.refreshToken());
        return ResponseEntity.noContent().build();
    }
}
