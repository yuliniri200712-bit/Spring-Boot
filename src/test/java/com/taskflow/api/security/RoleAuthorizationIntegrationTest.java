package com.taskflow.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflow.api.model.Role;
import com.taskflow.api.model.User;
import com.taskflow.api.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Roles: ADMIN puede todo; DEV tiene acceso a tareas; USER no tiene acceso a tareas (403 Forbidden).
 * DEV y USER no pueden crear o eliminar categorías; todos pueden consultar categorías, stats y health.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RoleAuthorizationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    /** Crea en la base de datos un usuario con rol DEV y devuelve su token de login. */
    private String loginAsNewDev() throws Exception {
        String username = "dev" + UUID.randomUUID().toString().substring(0, 8);
        userRepository.save(new User(username, passwordEncoder.encode("dev12345"), Role.DEV));
        return login(username, "dev12345");
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"" + username + "\", \"password\": \"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private long createTask(String token) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/tasks")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Tarea de roles\", \"description\": \"Prueba\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void tokenCarriesTheRoleOfEachUser() throws Exception {
        assertThat(jwtProvider.getRoleFromToken(login("admin", "admin123"))).isEqualTo("ADMIN");
        assertThat(jwtProvider.getRoleFromToken(login("user", "user123"))).isEqualTo("USER");
    }

    @Test
    void wrongPasswordForUserReturns401() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"user\", \"password\": \"admin123\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminHasFullAccessToTasks() throws Exception {
        String adminToken = login("admin", "admin123");

        mockMvc.perform(get("/api/v1/tasks").header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk());
        long id = createTask(adminToken);
        mockMvc.perform(get("/api/v1/tasks/" + id).header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/tasks/" + id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Tarea editada\", \"description\": \"ADMIN\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/v1/tasks/" + id + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true));
        mockMvc.perform(delete("/api/v1/tasks/" + id).header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isNoContent());
    }

    @Test
    void userHasNoAccessToAnyTaskOperation() throws Exception {
        String userToken = login("user", "user123");
        long id = createTask(login("admin", "admin123"));

        mockMvc.perform(get("/api/v1/tasks").header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/tasks/" + id).header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/tasks")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Tarea de USER\", \"description\": \"No debe crearse\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/tasks/" + id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Tarea editada\", \"description\": \"USER\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/v1/tasks/" + id + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/tasks/" + id).header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andExpect(status().isForbidden());
    }

    @Test
    void userKeepsAccessToNonTaskEndpoints() throws Exception {
        String userToken = login("user", "user123");

        mockMvc.perform(get("/api/v1/categories").header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/stats").header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/health").header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andExpect(status().isOk());
    }

    @Test
    void onlyAdminCanCreateAndDeleteCategories() throws Exception {
        String userToken = login("user", "user123");
        String adminToken = login("admin", "admin123");
        String body = "{\"name\": \"Cat-" + UUID.randomUUID().toString().substring(0, 8) + "\", \"description\": \"Roles\"}";

        mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        MvcResult created = mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/api/v1/categories/" + id).header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/categories/" + id).header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isNoContent());
    }

    @Test
    void validTokenWithoutRoleCannotAccessTasks() throws Exception {
        // Token firmado con la clave correcta pero sin claim "role": autenticado, pero sin acceso a tareas
        String noRoleToken = jwtProvider.generateToken("alguien", null);

        mockMvc.perform(get("/api/v1/categories").header(HttpHeaders.AUTHORIZATION, bearer(noRoleToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/tasks").header(HttpHeaders.AUTHORIZATION, bearer(noRoleToken)))
                .andExpect(status().isForbidden());
    }

    @Test
    void withoutTokenStillReturns401NotForbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/tasks/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"X\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void devTokenCarriesRoleDev() throws Exception {
        assertThat(jwtProvider.getRoleFromToken(loginAsNewDev())).isEqualTo("DEV");
    }

    @Test
    void devHasFullAccessToTasks() throws Exception {
        String devToken = loginAsNewDev();

        mockMvc.perform(get("/api/v1/tasks").header(HttpHeaders.AUTHORIZATION, bearer(devToken)))
                .andExpect(status().isOk());
        long id = createTask(devToken);
        mockMvc.perform(get("/api/v1/tasks/" + id).header(HttpHeaders.AUTHORIZATION, bearer(devToken)))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/tasks/" + id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(devToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Tarea editada\", \"description\": \"DEV\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/v1/tasks/" + id + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, bearer(devToken)))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/tasks/" + id).header(HttpHeaders.AUTHORIZATION, bearer(devToken)))
                .andExpect(status().isNoContent());
    }

    @Test
    void devCanReadButNotManageCategories() throws Exception {
        String devToken = loginAsNewDev();

        mockMvc.perform(get("/api/v1/categories").header(HttpHeaders.AUTHORIZATION, bearer(devToken)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, bearer(devToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"CatDev\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/categories/1").header(HttpHeaders.AUTHORIZATION, bearer(devToken)))
                .andExpect(status().isForbidden());
    }

    @Test
    void forbiddenResponseHasJsonBodyExplainingTheReason() throws Exception {
        String userToken = login("user", "user123");

        mockMvc.perform(get("/api/v1/tasks").header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Acceso Denegado"))
                .andExpect(jsonPath("$.message").value(
                        "El usuario 'user' con rol USER no tiene permisos para acceder a este recurso."))
                .andExpect(jsonPath("$.path").value("/api/v1/tasks"))
                .andExpect(jsonPath("$.timestamp").exists());

        // También al intentar crear categorías con rol DEV
        mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, bearer(loginAsNewDev()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"CatDev\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Acceso Denegado"))
                .andExpect(jsonPath("$.message", org.hamcrest.Matchers.containsString("con rol DEV")))
                .andExpect(jsonPath("$.path").value("/api/v1/categories"));
    }
}
