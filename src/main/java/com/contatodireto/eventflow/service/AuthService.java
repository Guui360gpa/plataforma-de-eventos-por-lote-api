package com.contatodireto.eventflow.service;

import com.contatodireto.eventflow.dto.LoginRequest;
import com.contatodireto.eventflow.dto.TokenResponse;
import com.contatodireto.eventflow.exception.ForbiddenException;
import com.contatodireto.eventflow.exception.InvalidCredentialsException;
import com.contatodireto.eventflow.exception.InvalidTokenException;
import com.contatodireto.eventflow.model.RefreshToken;
import com.contatodireto.eventflow.model.User;
import com.contatodireto.eventflow.repository.RefreshTokenRepository;
import com.contatodireto.eventflow.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock clock;
    private final long accessExpiration;
    private final long refreshExpiration;

    public AuthService(UserRepository userRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       Clock clock,
                       @Value("${jwt.expiration}") long accessExpiration,
                       @Value("${jwt.refresh-expiration}") long refreshExpiration) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.clock = clock;
        this.accessExpiration = accessExpiration;
        this.refreshExpiration = refreshExpiration;
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new InvalidCredentialsException("Unauthorized"));
        if (user.isBanned() || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new InvalidCredentialsException("Unauthorized");
        }
        return issueTokens(user);
    }

    @Transactional
    public TokenResponse refresh(String refreshToken) {
        RefreshToken stored = refreshTokenRepository.findByToken(refreshToken)
                .orElseThrow(() -> new InvalidTokenException("Unauthorized"));
        User user = stored.getUser();
        if (user.isBanned() || stored.getExpiresIn().isBefore(Instant.now(clock))) {
            throw new InvalidTokenException("Unauthorized");
        }
        if (Boolean.TRUE.equals(stored.getRevoked())) {
            List<RefreshToken> tokens = refreshTokenRepository.findAllByUser(user);
            tokens.forEach(token -> token.setRevoked(true));
            refreshTokenRepository.saveAll(tokens);
            throw new InvalidTokenException("Unauthorized");
        }
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);
        return issueTokens(user);
    }

    @Transactional
    public void logout(User user, String refreshToken) {
        RefreshToken stored = refreshTokenRepository.findByToken(refreshToken)
                .orElseThrow(() -> new InvalidTokenException("Unauthorized"));
        if (!stored.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("Forbidden");
        }
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);
    }

    private TokenResponse issueTokens(User user) {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setToken(jwtService.generateRefreshToken(user));
        refreshToken.setExpiresIn(Instant.now(clock).plusMillis(refreshExpiration));
        refreshToken.setRevoked(false);
        refreshTokenRepository.save(refreshToken);
        return new TokenResponse(jwtService.generateAccessToken(user), refreshToken.getToken(), accessExpiration);
    }
}
