package com.taskflow.api.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiDocumentationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void apiDocsContainsTagsOperationsResponsesAndSchemas() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                // @Tag
                .andExpect(jsonPath("$.tags[*].name",
                        hasItems("Tareas", "Categorías", "Estadísticas", "Health Check")))
                // @Operation
                .andExpect(jsonPath("$.paths['/api/v1/tasks'].post.summary").value("Crear una tarea"))
                .andExpect(jsonPath("$.paths['/api/v1/tasks/{id}'].delete.summary").value("Eliminar una tarea"))
                // @ApiResponses
                .andExpect(jsonPath("$.paths['/api/v1/tasks'].post.responses['201'].description")
                        .value("Tarea creada correctamente"))
                .andExpect(jsonPath("$.paths['/api/v1/tasks/{id}'].get.responses['404']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/categories'].post.responses['409']").exists())
                // @Schema
                .andExpect(jsonPath("$.components.schemas.TaskRequestDTO.properties.title.example")
                        .value("Configurar Bean Validation"))
                // Sesión 4.1: las respuestas de error documentan el contrato ErrorResponseDTO
                .andExpect(jsonPath("$.components.schemas.ErrorResponseDTO").exists())
                .andExpect(jsonPath("$.components.schemas.TaskRequestDTO.required", hasItem("title")))
                .andExpect(jsonPath("$.components.schemas.CategoryRequestDTO.properties.name.example")
                        .value("Trabajo"));
    }

    @Test
    void apiDocsDeclareBearerJwtSchemeAndPublicAuthEndpoints() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                // Botón "Authorize" de Swagger: esquema HTTP Bearer con formato JWT
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"))
                .andExpect(jsonPath("$.security[0].bearerAuth").exists())
                // Registro y login son públicos: sin requisito de seguridad
                .andExpect(jsonPath("$.paths['/api/v1/auth/register'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/v1/auth/register'].post.responses['409']").exists())
                // Tareas: solo ADMIN y DEV; se documentan 401 y 403 en todas sus operaciones
                .andExpect(jsonPath("$.paths['/api/v1/tasks'].get.responses['403'].description", containsString("solo los roles ADMIN y DEV")))
                .andExpect(jsonPath("$.paths['/api/v1/tasks/{id}'].delete.responses['403'].content['*/*'].schema['$ref']").value("#/components/schemas/ErrorResponseDTO"))
                .andExpect(jsonPath("$.paths['/api/v1/tasks'].post.responses['401']").exists())
                .andExpect(jsonPath("$.tags[?(@.name == 'Tareas')].description", hasItem(containsString("roles ADMIN y DEV"))));
    }

    @Test
    void swaggerUiIsAvailable() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
