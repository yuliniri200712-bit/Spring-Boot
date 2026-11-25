package com.taskflow.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@Tag(name = "Health Check", description = "Verificación del estado del servicio")
@RestController
@RequestMapping("/api/v1/health")
public class HealthCheckController {

    @Operation(summary = "Verificar el estado del servicio")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "El servicio está en ejecución")
    })
    @GetMapping
    public Map<String, Object> checkHealth() {
        return Map.of(
                "status", "UP",
                "service", "TaskFlow API",
                "timestamp", LocalDateTime.now()
        );
    }

    @Operation(summary = "Mensaje de bienvenida")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mensaje de bienvenida")
    })
    @GetMapping("/mensaje")
    public String obtenerMensaje() {
        return "¡Hola desde TaskFlow API!";
    }
}
