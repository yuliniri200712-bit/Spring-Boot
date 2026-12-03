package com.taskflow.api.exception;

import com.taskflow.api.repository.CategoryRepository;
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

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Criterio de éxito Sesión 4.1: todo error de validación, recurso no encontrado, duplicado o
 * error inesperado responde con ErrorResponseDTO y el código HTTP correspondiente, sin trazas.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(AuthenticatedMockMvcConfig.class)
class GlobalExceptionHandlerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @BeforeEach
    void cleanDatabase() {
        taskRepository.deleteAll();
        categoryRepository.deleteAll();
    }

    // ---------- 400 Bad Request: validación de TaskRequestDTO ----------

    @Test
    void emptyTitleReturns400WithStructuredValidationErrors() throws Exception {
        // Consigna 4: título vacío ("")
        mockMvc.perform(post("/api/v1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"\", \"description\": \"Sin título\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Error de Validación"))
                .andExpect(jsonPath("$.message")
                        .value("Uno o más campos enviados en la solicitud contienen valores inválidos."))
                .andExpect(jsonPath("$.path").value("/api/v1/tasks"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.validationErrors.title").exists())
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    void missingTitleReturns400() throws Exception {
        mockMvc.perform(post("/api/v1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.title")
                        .value("El título de la tarea no puede estar vacío"));
    }

    @Test
    void shortTitleReturns400WithSizeMessage() throws Exception {
        mockMvc.perform(post("/api/v1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"ab\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.title")
                        .value("El título debe tener entre 3 y 100 caracteres"));
    }

    @Test
    void longDescriptionReturns400() throws Exception {
        String longDescription = "x".repeat(501);
        mockMvc.perform(post("/api/v1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Tarea válida\", \"description\": \"" + longDescription + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.description")
                        .value("La descripción no puede superar los 500 caracteres"));
    }

    @Test
    void putAlsoValidatesBody() throws Exception {
        mockMvc.perform(put("/api/v1/tasks/{id}", 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.title").exists());
    }

    // ---------- 400 Bad Request: validación de CategoryRequestDTO (Consigna 1) ----------

    @Test
    void blankCategoryNameReturns400() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"   \", \"description\": \"Sin nombre\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Error de Validación"))
                .andExpect(jsonPath("$.validationErrors.name")
                        .value("El nombre de la categoría no puede estar vacío"));
    }

    @Test
    void longCategoryDescriptionReturns400() throws Exception {
        String longDescription = "x".repeat(256);
        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Trabajo\", \"description\": \"" + longDescription + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.description")
                        .value("La descripción no puede superar los 255 caracteres"));
    }

    // ---------- 404 Not Found: ResourceNotFoundException ----------

    @Test
    void unknownTaskReturns404WithErrorResponse() throws Exception {
        mockMvc.perform(get("/api/v1/tasks/{id}", 9999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Recurso No Encontrado"))
                .andExpect(jsonPath("$.message").value("No se encontró la tarea con id 9999"))
                .andExpect(jsonPath("$.path").value("/api/v1/tasks/9999"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                // @JsonInclude(NON_NULL): sin errores de validación no aparece el campo
                .andExpect(jsonPath("$.validationErrors").doesNotExist());

        mockMvc.perform(put("/api/v1/tasks/{id}", 9999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Tarea válida\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Recurso No Encontrado"));

        mockMvc.perform(patch("/api/v1/tasks/{id}/complete", 9999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Recurso No Encontrado"));

        mockMvc.perform(delete("/api/v1/tasks/{id}", 9999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Recurso No Encontrado"));
    }

    @Test
    void unknownCategoryDeleteReturns404WithErrorResponse() throws Exception {
        mockMvc.perform(delete("/api/v1/categories/{id}", 9999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Recurso No Encontrado"))
                .andExpect(jsonPath("$.message").value("No se encontró la categoría con id 9999"))
                .andExpect(jsonPath("$.path").value("/api/v1/categories/9999"));
    }

    // ---------- 409 Conflict: DuplicateResourceException (Consignas 2 y 3) ----------

    @Test
    void duplicateCategoryReturns409WithErrorResponse() throws Exception {
        String body = "{\"name\": \"Estudio\", \"description\": \"Cursos\"}";
        mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"ESTUDIO\", \"description\": \"Otra\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Recurso Duplicado"))
                .andExpect(jsonPath("$.message").value("Ya existe una categoría con el nombre 'ESTUDIO'"))
                .andExpect(jsonPath("$.path").value("/api/v1/categories"))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    // ---------- 500 Internal Server Error: manejador genérico ----------

    @Test
    void unexpectedErrorReturns500WithGenericMessageAndNoTrace() throws Exception {
        // El nombre supera los 50 caracteres de la columna: falla en la base de datos (error no controlado)
        String tooLongName = "N".repeat(60);
        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"" + tooLongName + "\", \"description\": \"x\"}"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Error Interno del Servidor"))
                .andExpect(jsonPath("$.message")
                        .value("Ocurrió un error inesperado en el sistema. Por favor contacte al administrador."))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(content().string(not(containsString("Exception"))));
    }
}
