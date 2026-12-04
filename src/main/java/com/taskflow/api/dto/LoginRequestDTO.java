package com.taskflow.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Credenciales para inicio de sesión")
public record LoginRequestDTO(
        @NotBlank(message = "El nombre de usuario es obligatorio")
        @Schema(example = "admin")
        String username,

        @NotBlank(message = "La contraseña es obligatoria")
        @Schema(example = "admin123")
        String password
) {}
