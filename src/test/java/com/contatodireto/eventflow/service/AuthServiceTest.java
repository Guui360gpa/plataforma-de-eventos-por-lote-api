package com.contatodireto.eventflow.service;

import com.contatodireto.eventflow.Enum.Role;
import com.contatodireto.eventflow.dto.LoginRequest;
import com.contatodireto.eventflow.exception.InvalidCredentialsException;
import com.contatodireto.eventflow.exception.InvalidTokenException;
import com.contatodireto.eventflow.model.RefreshToken;
import com.contatodireto.eventflow.model.User;
import com.contatodireto.eventflow.repository.RefreshTokenRepository;
import com.contatodireto.eventflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static com.contatodireto.eventflow.service.Fixtures.CLOCK;
import static com.contatodireto.eventflow.service.Fixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock RefreshTokenRepository refreshTokenRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtService jwtService;

    AuthService service;
    User user = user(1, Role.PARTICIPANT);

    @BeforeEach
    void setUp() {
        service = new AuthService(userRepository, refreshTokenRepository, passwordEncoder, jwtService, CLOCK,
                900_000, 604_800_000);
        user.setPassword("hash");
    }

    @Test
    void loginRejectsWrongPassword() {
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("errada", "hash")).thenReturn(false);
        assertThatThrownBy(() -> service.login(new LoginRequest(user.getEmail(), "errada")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void loginRejectsBannedUser() {
        user.setBanned(true);
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        assertThatThrownBy(() -> service.login(new LoginRequest(user.getEmail(), "certa")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void refreshRotatesTheToken() {
        RefreshToken stored = token(false);
        when(refreshTokenRepository.findByToken("r1")).thenReturn(Optional.of(stored));
        when(jwtService.generateRefreshToken(user)).thenReturn("r2");
        when(jwtService.generateAccessToken(user)).thenReturn("a2");

        var response = service.refresh("r1");

        assertThat(stored.getRevoked()).isTrue();
        assertThat(response.refreshToken()).isEqualTo("r2");
        assertThat(response.accessToken()).isEqualTo("a2");
    }

    @Test
    void reusingARevokedTokenRevokesAllTokensOfTheUser() {
        RefreshToken reused = token(true);
        RefreshToken other = token(false);
        when(refreshTokenRepository.findByToken("r1")).thenReturn(Optional.of(reused));
        when(refreshTokenRepository.findAllByUser(user)).thenReturn(List.of(reused, other));

        assertThatThrownBy(() -> service.refresh("r1")).isInstanceOf(InvalidTokenException.class);
        assertThat(other.getRevoked()).isTrue();
    }

    private RefreshToken token(boolean revoked) {
        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setToken("r1");
        token.setRevoked(revoked);
        token.setExpiresIn(Instant.now(CLOCK).plusSeconds(3600));
        return token;
    }
}
