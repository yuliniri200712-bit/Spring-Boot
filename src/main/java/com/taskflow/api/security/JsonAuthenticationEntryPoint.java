package com.taskflow.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflow.api.dto.ErrorResponseDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Respuesta 401 Unauthorized con cuerpo JSON (mismo formato ErrorResponseDTO del Reto 4.1)
 * cuando la petición a una ruta protegida no trae token o el token es inválido/expirado.
 */
@Component
public class JsonAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private static final String BEARER_PREFIX = "Bearer ";

    private final ObjectMapper objectMapper;

    public JsonAuthenticationEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        String authorizationHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        String message = (authorizationHeader == null || !authorizationHeader.startsWith(BEARER_PREFIX))
                ? "Se requiere autenticación: incluya el encabezado 'Authorization: Bearer <token>'. "
                        + "Obtenga el token en /api/v1/auth/login."
                : "El token JWT es inválido o ha expirado. Inicie sesión nuevamente en /api/v1/auth/login.";

        ErrorResponseDTO body = new ErrorResponseDTO(
                HttpStatus.UNAUTHORIZED.value(),
                "No Autorizado",
                message,
                request.getRequestURI());

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(), body);
    }
}
