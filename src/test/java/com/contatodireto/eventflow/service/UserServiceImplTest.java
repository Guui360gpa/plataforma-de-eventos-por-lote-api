package com.contatodireto.eventflow.service;

import com.contatodireto.eventflow.Enum.Role;
import com.contatodireto.eventflow.dto.UserRegisterDto;
import com.contatodireto.eventflow.exception.EmailAlreadyRegisteredException;
import com.contatodireto.eventflow.exception.ForbiddenException;
import com.contatodireto.eventflow.model.RefreshToken;
import com.contatodireto.eventflow.model.User;
import com.contatodireto.eventflow.repository.RefreshTokenRepository;
import com.contatodireto.eventflow.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static com.contatodireto.eventflow.service.Fixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock UserRepository userRepository;
    @Mock RefreshTokenRepository refreshTokenRepository;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks UserServiceImpl service;

    @Test
    void registerAlwaysCreatesParticipantWithHashedPassword() {
        when(passwordEncoder.encode("senha-forte")).thenReturn("hash");
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.register(new UserRegisterDto("Ana", "ana@test.dev", "senha-forte"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getRole()).isEqualTo(Role.PARTICIPANT);
        assertThat(saved.getValue().getPassword()).isEqualTo("hash");
    }

    @Test
    void registerRejectsDuplicatedEmail() {
        when(userRepository.existsByEmail("ana@test.dev")).thenReturn(true);
        assertThatThrownBy(() -> service.register(new UserRegisterDto("Ana", "ana@test.dev", "senha-forte")))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
    }

    @Test
    void banRevokesActiveRefreshTokens() {
        User target = user(5, Role.PARTICIPANT);
        RefreshToken token = new RefreshToken();
        token.setRevoked(false);
        when(userRepository.findById(5L)).thenReturn(Optional.of(target));
        when(refreshTokenRepository.findAllByUserAndRevokedFalse(target)).thenReturn(List.of(token));

        service.banUser(5L);

        assertThat(target.isBanned()).isTrue();
        assertThat(token.getRevoked()).isTrue();
        verify(userRepository).save(target);
        verify(refreshTokenRepository).saveAll(List.of(token));
    }

    @Test
    void adminCannotBeBanned() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1, Role.ADMIN)));
        assertThatThrownBy(() -> service.banUser(1L)).isInstanceOf(ForbiddenException.class);
    }
}
