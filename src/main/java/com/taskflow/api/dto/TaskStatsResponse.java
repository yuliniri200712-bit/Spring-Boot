package com.taskflow.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Estadísticas de las tareas registradas")
public class TaskStatsResponse {

    @Schema(description = "Número total de tareas", example = "2")
    private final int totalTasks;

    @Schema(description = "Número de tareas completadas", example = "1")
    private final int completedTasks;

    @Schema(description = "Número de tareas pendientes", example = "1")
    private final int pendingTasks;

    @Schema(description = "Entorno configurado en application.yaml", example = "Desarrollo Local (MySQL)")
    private final String environment;

    @Schema(description = "Fecha y hora en que se calcularon las estadísticas", example = "2026-12-01T19:15:00")
    private final LocalDateTime generatedAt;

    public TaskStatsResponse(int totalTasks, int completedTasks, int pendingTasks, String environment) {
        this.totalTasks = totalTasks;
        this.completedTasks = completedTasks;
        this.pendingTasks = pendingTasks;
        this.environment = environment;
        this.generatedAt = LocalDateTime.now();
    }

    public int getTotalTasks() { return totalTasks; }
    public int getCompletedTasks() { return completedTasks; }
    public int getPendingTasks() { return pendingTasks; }
    public String getEnvironment() { return environment; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
}
