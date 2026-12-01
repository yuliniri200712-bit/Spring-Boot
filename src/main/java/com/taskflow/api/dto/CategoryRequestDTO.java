package com.taskflow.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos de entrada para crear una categoría")
public record CategoryRequestDTO(
        // Reto 4.1 - Consigna 1
        @NotBlank(message = "El nombre de la categoría no puede estar vacío")
        @Schema(description = "Nombre único de la categoría", example = "Trabajo")
        String name,

        @Size(max = 255, message = "La descripción no puede superar los 255 caracteres")
        @Schema(description = "Descripción de la categoría (máximo 255 caracteres)",
                example = "Proyectos laborales y entregables")
        String description
) {}
