package com.taskflow.api.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Agrega a Swagger UI el botón "Authorize" para pegar el token JWT.
 * Todas las operaciones envían "Authorization: Bearer <token>" salvo las marcadas
 * como públicas (AuthController).
 */
@Configuration
@OpenAPIDefinition(security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
@SecurityScheme(
        name = OpenApiConfig.BEARER_AUTH,
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Pegue solo el token devuelto por /api/v1/auth/login (sin la palabra Bearer)")
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearerAuth";
}
