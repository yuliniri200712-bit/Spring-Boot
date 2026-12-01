package com.taskflow.api.dto;

import com.taskflow.api.model.Task;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Datos de una tarea devueltos por la API")
public record TaskResponseDTO(
        @Schema(description = "Identificador único de la tarea", example = "1")
        Long id,

        @Schema(description = "Título de la tarea", example = "Diseñar DTOs REST")
        String title,

        @Schema(description = "Descripción de la tarea", example = "Implementar Java Records y ResponseEntity en TaskFlow API")
        String description,

        @Schema(description = "Indica si la tarea está completada", example = "false")
        boolean completed,

        @Schema(description = "Fecha y hora de creación", example = "2026-12-01T19:15:00")
        LocalDateTime createdAt
) {
    public static TaskResponseDTO fromEntity(Task task) {
        return new TaskResponseDTO(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.isCompleted(),
                task.getCreatedAt()
        );
    }
}
