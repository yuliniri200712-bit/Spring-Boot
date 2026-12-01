package com.taskflow.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflow.api.dto.TaskRequestDTO;
import com.taskflow.api.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import com.taskflow.api.security.AuthenticatedMockMvcConfig;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(AuthenticatedMockMvcConfig.class)
class TaskControllerIntegrationTest {

    private static final String BASE_URL = "/api/v1/tasks";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TaskRepository taskRepository;

    @BeforeEach
    void cleanDatabase() {
        taskRepository.deleteAll();
    }

    private long createTask(String title, String description) throws Exception {
        MvcResult result = mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TaskRequestDTO(title, description))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void postCreatesTaskAndReturns201WithLocationHeader() throws Exception {
        String body = """
                {
                  "title": "Diseñar DTOs REST",
                  "description": "Implementar Java Records y ResponseEntity en TaskFlow API"
                }
                """;

        MvcResult result = mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("Diseñar DTOs REST"))
                .andExpect(jsonPath("$.description").value("Implementar Java Records y ResponseEntity en TaskFlow API"))
                .andExpect(jsonPath("$.completed").value(false))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andReturn();

        long id = objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
        org.assertj.core.api.Assertions.assertThat(result.getResponse().getHeader("Location"))
                .isEqualTo("http://localhost/api/v1/tasks/" + id);
    }

    @Test
    void getAllReturns200WithDtoList() throws Exception {
        createTask("Tarea A", "Descripción A");
        createTask("Tarea B", "Descripción B");

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].title", containsInAnyOrder("Tarea A", "Tarea B")));
    }

    @Test
    void getAllFiltersByCompletedAndBySearch() throws Exception {
        long id = createTask("Configurar MySQL", "Conector J");
        createTask("Diseñar DTOs", "Records");
        mockMvc.perform(patch(BASE_URL + "/{id}/complete", id)).andExpect(status().isOk());

        mockMvc.perform(get(BASE_URL).param("completed", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Configurar MySQL"));

        mockMvc.perform(get(BASE_URL).param("completed", "false"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Diseñar DTOs"));

        mockMvc.perform(get(BASE_URL).param("search", "mysql"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Configurar MySQL"));

        // Un texto en blanco no filtra: devuelve todas
        mockMvc.perform(get(BASE_URL).param("search", "   "))
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void getByIdReturns200OrNotFound() throws Exception {
        long id = createTask("Tarea", "Detalle");

        mockMvc.perform(get(BASE_URL + "/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Tarea"));

        mockMvc.perform(get(BASE_URL + "/{id}", 9999))
                .andExpect(status().isNotFound());
    }

    @Test
    void putUpdatesTaskOrReturnsNotFound() throws Exception {
        long id = createTask("Original", "Original");
        String body = objectMapper.writeValueAsString(new TaskRequestDTO("Actualizada", "Nueva descripción"));

        mockMvc.perform(put(BASE_URL + "/{id}", id).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Actualizada"))
                .andExpect(jsonPath("$.description").value("Nueva descripción"));

        mockMvc.perform(put(BASE_URL + "/{id}", 9999).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound());
    }

    @Test
    void patchMarksTaskAsCompletedOrReturnsNotFound() throws Exception {
        long id = createTask("Pendiente", "Por completar");

        mockMvc.perform(patch(BASE_URL + "/{id}/complete", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true));

        mockMvc.perform(patch(BASE_URL + "/{id}/complete", 9999))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteReturns204ThenNotFound() throws Exception {
        long id = createTask("Eliminar", "Temporal");

        mockMvc.perform(delete(BASE_URL + "/{id}", id))
                .andExpect(status().isNoContent())
                .andExpect(content().string(emptyString()));

        mockMvc.perform(get(BASE_URL + "/{id}", id)).andExpect(status().isNotFound());
        mockMvc.perform(delete(BASE_URL + "/{id}", id)).andExpect(status().isNotFound());
    }
}
