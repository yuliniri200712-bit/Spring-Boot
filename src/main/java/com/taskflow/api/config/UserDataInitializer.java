package com.taskflow.api.config;

import com.taskflow.api.model.Role;
import com.taskflow.api.model.User;
import com.taskflow.api.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Crea los usuarios iniciales si todavía no existen, para que siga funcionando
 * el login de la guía 5.1 (admin / admin123) y haya un usuario de ejemplo con rol USER.
 */
@Component
public class UserDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(UserDataInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserDataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        createIfMissing("admin", "admin123", Role.ADMIN);
        createIfMissing("user", "user123", Role.USER);
    }

    private void createIfMissing(String username, String rawPassword, Role role) {
        if (!userRepository.existsByUsernameIgnoreCase(username)) {
            userRepository.save(new User(username, passwordEncoder.encode(rawPassword), role));
            log.info("Usuario inicial creado: {} ({})", username, role);
        }
    }
}
