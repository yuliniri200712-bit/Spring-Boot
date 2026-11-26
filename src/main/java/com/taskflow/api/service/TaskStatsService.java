package com.taskflow.api.service;

import com.taskflow.api.dto.TaskResponseDTO;
import com.taskflow.api.dto.TaskStatsResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TaskStatsService {

    private final TaskService taskService;
    private final String environment;

    // Inyección de dependencias explícita por constructor
    public TaskStatsService(
            TaskService taskService,
            @Value("${taskflow.environment:Desconocido}") String environment) {
        this.taskService = taskService;
        this.environment = environment;
    }

    public TaskStatsResponse calculateStats() {
        // Sesión 3.1: TaskService ahora devuelve DTOs; sin filtros = todas las tareas
        List<TaskResponseDTO> tasks = taskService.getAllTasks(null, null);

        int total = tasks.size();
        int completed = (int) tasks.stream().filter(TaskResponseDTO::completed).count();
        int pending = total - completed;

        return new TaskStatsResponse(total, completed, pending, environment);
    }
}
