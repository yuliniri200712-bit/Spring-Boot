package com.taskflow.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflow.api.model.User;
import com.taskflow.api.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Registro de usuarios en base de datos con contraseña cifrada (BCrypt) y rol USER.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthRegistrationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtProvider jwtProvider;

    private static String uniqueUsername() {
        return "u" + UUID.randomUUID().toString().substring(0, 8);
    }

    private ResultActions register(String json) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private ResultActions login(String username, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\": \"" + username + "\", \"password\": \"" + password + "\"}"));
    }

    @Test
    void registerCreatesUserWithRoleUserAndWithoutExposingPassword() throws Exception {
        String username = uniqueUsername();

        register("{\"username\": \"" + username + "\", \"password\": \"secreta123\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist());

        // En la base de datos se guarda el hash BCrypt, no el texto plano
        User saved = userRepository.findByUsername(username).orElseThrow();
        assertThat(saved.getPassword()).startsWith("$2").isNotEqualTo("secreta123");
    }

    @Test
    void registeredUserCanLoginAndUseTheApiWithRoleUser() throws Exception {
        String username = uniqueUsername();
        register("{\"username\": \"" + username + "\", \"password\": \"secreta123\"}")
                .andExpect(status().isCreated());

        MvcResult result = login(username, "secreta123")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn();
        String token = objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();

        assertThat(jwtProvider.getUsernameFromToken(token)).isEqualTo(username);
        assertThat(jwtProvider.getRoleFromToken(token)).isEqualTo("USER");

        mockMvc.perform(get("/api/v1/categories").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/tasks").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void registeredUserWithWrongPasswordGets401() throws Exception {
        String username = uniqueUsername();
        register("{\"username\": \"" + username + "\", \"password\": \"secreta123\"}")
                .andExpect(status().isCreated());

        login(username, "otraClave").andExpect(status().isUnauthorized());
    }

    @Test
    void cannotSelfAssignAdminRoleWhenRegistering() throws Exception {
        String username = uniqueUsername();

        // El campo "role" no forma parte del DTO: se ignora y el usuario queda como USER
        register("{\"username\": \"" + username + "\", \"password\": \"secreta123\", \"role\": \"ADMIN\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void duplicateUsernameReturns409() throws Exception {
        register("{\"username\": \"admin\", \"password\": \"cualquiera\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Recurso Duplicado"))
                .andExpect(jsonPath("$.message", containsString("admin")));

        // Tampoco se puede variando mayúsculas
        register("{\"username\": \"ADMIN\", \"password\": \"cualquiera\"}")
                .andExpect(status().isConflict());
    }

    @Test
    void invalidRegisterDataReturns400WithValidationErrors() throws Exception {
        register("{\"username\": \"ab\", \"password\": \"123\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.username")
                        .value("El nombre de usuario debe tener entre 3 y 50 caracteres"))
                .andExpect(jsonPath("$.validationErrors.password")
                        .value("La contraseña debe tener entre 6 y 72 caracteres"));

        register("{\"username\": \"con espacio\", \"password\": \"secreta123\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.username").exists());
    }

    @Test
    void initialUsersExistWithEncryptedPasswords() throws Exception {
        assertThat(userRepository.findByUsername("admin").orElseThrow().getPassword()).startsWith("$2");
        login("admin", "admin123").andExpect(status().isOk());
        login("user", "user123").andExpect(status().isOk());
    }

    @Test
    void registerIsPublic() throws Exception {
        // Sin token y sin 401: /api/v1/auth/** es de libre acceso
        register("{\"username\": \"" + uniqueUsername() + "\", \"password\": \"secreta123\"}")
                .andExpect(status().isCreated());
    }
}
