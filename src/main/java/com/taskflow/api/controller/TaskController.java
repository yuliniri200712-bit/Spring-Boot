package com.taskflow.api.controller;

import com.taskflow.api.dto.ErrorResponseDTO;
import com.taskflow.api.dto.TaskRequestDTO;
import com.taskflow.api.dto.TaskResponseDTO;
import com.taskflow.api.exception.ResourceNotFoundException;
import com.taskflow.api.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@Tag(name = "Tareas", description = "Gestión de las tareas de TaskFlow API. Acceso exclusivo para los roles ADMIN y DEV "
        + "(el rol USER recibe 403 Forbidden)")
// Respuestas de seguridad comunes a todas las operaciones de tareas (definidas en SecurityConfig)
@ApiResponses({
        @ApiResponse(responseCode = "401", description = "Sin token o token inválido/expirado",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
        @ApiResponse(responseCode = "403", description = "Acceso denegado: solo los roles ADMIN y DEV pueden gestionar tareas "
                + "(el rol USER no tiene acceso)",
                content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
})
@RestController
@RequestMapping("/api/v1/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @Operation(summary = "Listar tareas",
            description = "Devuelve todas las tareas. Se puede filtrar por estado (completed) o buscar por texto en el título (search).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de tareas obtenida correctamente")
    })
    @GetMapping
    public ResponseEntity<List<TaskResponseDTO>> getAllTasks(
            @Parameter(description = "Filtra por estado: true = completadas, false = pendientes")
            @RequestParam(required = false) Boolean completed,
            @Parameter(description = "Texto a buscar en el título (no distingue mayúsculas)")
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(taskService.getAllTasks(completed, search));
    }

    @Operation(summary = "Obtener una tarea por id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tarea encontrada"),
            @ApiResponse(responseCode = "404", description = "No existe una tarea con ese id",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<TaskResponseDTO> getTaskById(@PathVariable Long id) {
        return taskService.getTaskById(id)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> taskNotFound(id));
    }

    @Operation(summary = "Crear una tarea",
            description = "Registra una nueva tarea pendiente y devuelve la cabecera Location con la URL del recurso creado.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Tarea creada correctamente"),
            @ApiResponse(responseCode = "400", description = "Error de validación en los datos enviados",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PostMapping
    public ResponseEntity<TaskResponseDTO> createTask(@Valid @RequestBody TaskRequestDTO requestDTO) {
        TaskResponseDTO createdTask = taskService.createTask(requestDTO);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(createdTask.id())
                .toUri();
        return ResponseEntity.created(location).body(createdTask);
    }

    @Operation(summary = "Actualizar una tarea", description = "Reemplaza el título y la descripción de una tarea existente.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tarea actualizada correctamente"),
            @ApiResponse(responseCode = "400", description = "Error de validación en los datos enviados",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "No existe una tarea con ese id",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PutMapping("/{id}")
    public ResponseEntity<TaskResponseDTO> updateTask(
            @PathVariable Long id,
            @Valid @RequestBody TaskRequestDTO requestDTO) {
        return taskService.updateTask(id, requestDTO)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> taskNotFound(id));
    }

    @Operation(summary = "Marcar una tarea como completada")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tarea marcada como completada"),
            @ApiResponse(responseCode = "404", description = "No existe una tarea con ese id",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @PatchMapping("/{id}/complete")
    public ResponseEntity<TaskResponseDTO> markAsCompleted(@PathVariable Long id) {
        return taskService.markAsCompleted(id)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> taskNotFound(id));
    }

    @Operation(summary = "Eliminar una tarea")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Tarea eliminada correctamente"),
            @ApiResponse(responseCode = "404", description = "No existe una tarea con ese id",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable Long id) {
        if (taskService.deleteTask(id)) {
            return ResponseEntity.noContent().build();
        }
        throw taskNotFound(id);
    }

    private ResourceNotFoundException taskNotFound(Long id) {
        return new ResourceNotFoundException("No se encontró la tarea con id " + id);
    }
}
