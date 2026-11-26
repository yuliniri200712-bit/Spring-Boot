package com.taskflow.api.controller;

import com.taskflow.api.dto.TaskStatsResponse;
import com.taskflow.api.service.TaskStatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Estadísticas", description = "Métricas calculadas sobre las tareas")
@RestController
@RequestMapping("/api/v1/stats")
public class StatsController {

    private final TaskStatsService taskStatsService;

    // Inyección de dependencias por constructor
    public StatsController(TaskStatsService taskStatsService) {
        this.taskStatsService = taskStatsService;
    }

    @Operation(summary = "Obtener estadísticas de tareas",
            description = "Devuelve el total de tareas, cuántas están completadas y cuántas pendientes.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estadísticas calculadas correctamente")
    })
    @GetMapping
    public TaskStatsResponse getStats() {
        return taskStatsService.calculateStats();
    }
}
