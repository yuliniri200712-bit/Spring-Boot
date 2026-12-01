package com.taskflow.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Objeto de transferencia de datos para la creación o actualización de una tarea")
public record TaskRequestDTO(
        @NotBlank(message = "El título de la tarea no puede estar vacío")
        @Size(min = 3, max = 100, message = "El título debe tener entre 3 y 100 caracteres")
        @Schema(description = "Título descriptivo de la tarea", example = "Configurar Bean Validation")
        String title,

        @Size(max = 500, message = "La descripción no puede superar los 500 caracteres")
        @Schema(description = "Detalle de la tarea", example = "Agregar anotaciones @NotBlank y @Size en los DTOs")
        String description
) {}
