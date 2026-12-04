package com.taskflow.api.security;

import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcBuilderCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Configuración de pruebas: desde el Reto 5.1 los endpoints exigen token JWT.
 * Hace que cada petición de MockMvc lleve por defecto "Authorization: Bearer <token>",
 * para que las pruebas de los retos anteriores sigan verificando su lógica.
 */
@TestConfiguration
public class AuthenticatedMockMvcConfig {

    @Bean
    MockMvcBuilderCustomizer jwtAuthorizationHeader(JwtProvider jwtProvider) {
        String token = jwtProvider.generateToken("admin", "ADMIN");
        return builder -> builder.defaultRequest(get("/")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }
}
