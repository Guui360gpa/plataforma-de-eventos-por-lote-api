package com.contatodireto.eventflow.config;

import com.contatodireto.eventflow.Enum.Role;
import com.contatodireto.eventflow.model.User;
import com.contatodireto.eventflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Cria um usuário de cada papel para desenvolvimento, já que ADMIN e ORGANIZER não podem ser
 * criados pelo cadastro público. Só roda com APP_SEED_ENABLED=true; nunca ligar em produção.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DevDataSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.password}")
    private String password;

    @Override
    public void run(ApplicationArguments args) {
        create("Admin", "admin@eventflow.dev", Role.ADMIN);
        create("Organizador", "organizer@eventflow.dev", Role.ORGANIZER);
        create("Participante", "participant@eventflow.dev", Role.PARTICIPANT);
    }

    private void create(String name, String email, Role role) {
        if (userRepository.existsByEmail(email)) {
            return;
        }
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(role);
        user.setBanned(false);
        userRepository.save(user);
        log.info("Seed: usuário {} criado ({})", email, role);
    }
}
