package com.taskflow.api.controller;

import com.taskflow.api.model.Task;
import com.taskflow.api.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import com.taskflow.api.security.AuthenticatedMockMvcConfig;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(AuthenticatedMockMvcConfig.class)
class StatsAndHealthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TaskRepository taskRepository;

    @BeforeEach
    void setUp() {
        taskRepository.deleteAll();
        Task done = new Task("Completada", "Lista");
        done.setCompleted(true);
        taskRepository.saveAll(List.of(new Task("Pendiente 1", "A"), new Task("Pendiente 2", "B"), done));
    }

    @Test
    void healthReturnsUp() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("TaskFlow API"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void statsCountsTasksFromDatabaseAndInjectsEnvironment() throws Exception {
        mockMvc.perform(get("/api/v1/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTasks").value(3))
                .andExpect(jsonPath("$.completedTasks").value(1))
                .andExpect(jsonPath("$.pendingTasks").value(2))
                .andExpect(jsonPath("$.environment").value("Pruebas"))
                .andExpect(jsonPath("$.generatedAt").isNotEmpty());
    }
}
