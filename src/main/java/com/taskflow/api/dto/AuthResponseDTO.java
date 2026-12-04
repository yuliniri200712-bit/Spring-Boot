package com.taskflow.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Respuesta de autenticación con Token JWT")
public record AuthResponseDTO(
        @Schema(description = "Token JWT firmado digitalmente", example = "eyJhbGciOiJIUzI1NiJ9...")
        String token,

        @Schema(description = "Tipo de esquema de autorización", example = "Bearer")
        String tokenType
) {
    public AuthResponseDTO(String token) {
        this(token, "Bearer");
    }
}
