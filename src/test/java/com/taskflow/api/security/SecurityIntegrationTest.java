package com.taskflow.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Reto 5.1 - Consigna 3: verificación de seguridad con token JWT.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest {

    private static final String SECRET = "ClaveSecretaSuperSeguraParaTaskFlowApi2026!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String loginAndGetToken() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"admin\", \"password\": \"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    // Consigna 3.1: sin token -> 401 Unauthorized
    @Test
    void tasksWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/tasks"))
                .andExpect(status().isUnauthorized());
    }

    // Consigna 3.2: login con admin / admin123 devuelve el token
    @Test
    void loginWithValidCredentialsReturnsBearerToken() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"admin\", \"password\": \"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    // Consigna 3.3: con Authorization: Bearer <token> -> 200 OK
    @Test
    void tasksWithValidTokenReturns200() throws Exception {
        String token = loginAndGetToken();

        mockMvc.perform(get("/api/v1/tasks")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void loginWithWrongCredentialsReturns401() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"admin\", \"password\": \"incorrecta\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginWithBlankFieldsReturns400ValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"\", \"password\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.username").value("El nombre de usuario es obligatorio"))
                .andExpect(jsonPath("$.validationErrors.password").value("La contraseña es obligatoria"));
    }

    @Test
    void invalidOrTamperedTokenReturns401() throws Exception {
        String token = loginAndGetToken();

        mockMvc.perform(get("/api/v1/tasks")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-falso"))
                .andExpect(status().isUnauthorized());

        // Token modificado: la firma deja de coincidir
        mockMvc.perform(get("/api/v1/tasks")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token + "x"))
                .andExpect(status().isUnauthorized());

        // Sin el prefijo "Bearer " el filtro no lo toma en cuenta
        mockMvc.perform(get("/api/v1/tasks")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokenReturns401() throws Exception {
        // Mismo secreto pero expiración negativa: el token nace vencido
        String expiredToken = new JwtProvider(SECRET, -1000).generateToken("admin", "ADMIN");

        mockMvc.perform(get("/api/v1/tasks")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenSignedWithAnotherSecretReturns401() throws Exception {
        String foreignToken = new JwtProvider("OtraClaveSecretaDistintaDeLaDeTaskFlow2026!!", 60_000)
                .generateToken("admin", "ADMIN");

        mockMvc.perform(get("/api/v1/tasks")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + foreignToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void swaggerAndApiDocsArePublic() throws Exception {
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    @Test
    void anyOtherRouteRequiresAuthentication() throws Exception {
        // .anyRequest().authenticated(): health y stats también quedan protegidos
        mockMvc.perform(get("/api/v1/health")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/stats")).andExpect(status().isUnauthorized());
    }

    @Test
    void unauthorizedWithoutTokenHasJsonBody() throws Exception {
        mockMvc.perform(get("/api/v1/tasks"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("No Autorizado"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.startsWith("Se requiere autenticación")))
                .andExpect(jsonPath("$.path").value("/api/v1/tasks"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void unauthorizedWithInvalidOrExpiredTokenHasJsonBody() throws Exception {
        String expiredToken = new JwtProvider(SECRET, -1000).generateToken("admin", "ADMIN");

        mockMvc.perform(get("/api/v1/tasks").header(HttpHeaders.AUTHORIZATION, "Bearer token-falso"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("No Autorizado"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.startsWith("El token JWT es inválido o ha expirado")));

        mockMvc.perform(get("/api/v1/tasks").header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.startsWith("El token JWT es inválido o ha expirado")));
    }

    @Test
    void failedLoginHasJsonBody() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"admin\", \"password\": \"incorrecta\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Credenciales Inválidas"))
                .andExpect(jsonPath("$.message").value("Usuario o contraseña incorrectos."))
                .andExpect(jsonPath("$.path").value("/api/v1/auth/login"));

        // Usuario inexistente: mismo mensaje (no revela si el usuario existe)
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"noexiste\", \"password\": \"loquesea\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Usuario o contraseña incorrectos."));
    }
}
