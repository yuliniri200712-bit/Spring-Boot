package com.taskflow.api.service;

import com.taskflow.api.dto.LoginRequestDTO;
import com.taskflow.api.dto.RegisterRequestDTO;
import com.taskflow.api.dto.UserResponseDTO;
import com.taskflow.api.exception.DuplicateResourceException;
import com.taskflow.api.model.Role;
import com.taskflow.api.model.User;
import com.taskflow.api.repository.UserRepository;
import com.taskflow.api.security.JwtProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtProvider jwtProvider) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtProvider = jwtProvider;
    }

    /**
     * Registra un usuario nuevo con rol USER y la contraseña cifrada con BCrypt.
     * Lanza DuplicateResourceException (409) si el nombre de usuario ya existe.
     */
    @Transactional
    public UserResponseDTO register(RegisterRequestDTO request) {
        if (userRepository.existsByUsernameIgnoreCase(request.username())) {
            throw new DuplicateResourceException(
                    "Ya existe un usuario con el nombre '" + request.username() + "'");
        }
        User user = new User(request.username(), passwordEncoder.encode(request.password()), Role.USER);
        return UserResponseDTO.fromEntity(userRepository.save(user));
    }

    /**
     * Verifica las credenciales contra la base de datos y, si son correctas,
     * devuelve un token JWT con el usuario y su rol. Si no, devuelve Optional.empty().
     */
    @Transactional(readOnly = true)
    public Optional<String> login(LoginRequestDTO request) {
        return userRepository.findByUsername(request.username())
                .filter(user -> passwordEncoder.matches(request.password(), user.getPassword()))
                .map(user -> jwtProvider.generateToken(user.getUsername(), user.getRole().name()));
    }
}
