package com.taskflow.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflow.api.dto.CategoryRequestDTO;
import com.taskflow.api.repository.CategoryRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(AuthenticatedMockMvcConfig.class)
class CategoryControllerIntegrationTest {

    private static final String BASE_URL = "/api/v1/categories";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CategoryRepository categoryRepository;

    @BeforeEach
    void cleanDatabase() {
        categoryRepository.deleteAll();
    }

    private MvcResult postCategory(String name, String description) throws Exception {
        return mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CategoryRequestDTO(name, description))))
                .andReturn();
    }

    @Test
    void postCreatesCategoryAndReturns201WithLocationHeader() throws Exception {
        MvcResult result = mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CategoryRequestDTO("Trabajo", "Proyectos laborales y entregables"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Trabajo"))
                .andExpect(jsonPath("$.description").value("Proyectos laborales y entregables"))
                .andReturn();

        long id = objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
        assertThat(result.getResponse().getHeader("Location"))
                .isEqualTo("http://localhost/api/v1/categories/" + id);
    }

    @Test
    void postDuplicateNameReturns409RegardlessOfCase() throws Exception {
        assertThat(postCategory("Estudio", "Cursos").getResponse().getStatus()).isEqualTo(201);

        assertThat(postCategory("Estudio", "Otra").getResponse().getStatus()).isEqualTo(409);
        assertThat(postCategory("ESTUDIO", "Otra").getResponse().getStatus()).isEqualTo(409);

        assertThat(categoryRepository.count()).isEqualTo(1);
    }

    @Test
    void getAllReturns200WithDtoList() throws Exception {
        postCategory("Trabajo", "Proyectos laborales y entregables");
        postCategory("Personal", "Tareas del hogar y vida personal");

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].name", containsInAnyOrder("Trabajo", "Personal")));
    }

    @Test
    void deleteReturns204IfExistsAnd404IfNot() throws Exception {
        MvcResult created = postCategory("Temporal", "Para borrar");
        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete(BASE_URL + "/{id}", id))
                .andExpect(status().isNoContent())
                .andExpect(content().string(emptyString()));

        mockMvc.perform(delete(BASE_URL + "/{id}", id))
                .andExpect(status().isNotFound());
    }
}
