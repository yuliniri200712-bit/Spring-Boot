package com.taskflow.api.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Reto 5.2 - Consigna 1: los orígenes se leen dinámicamente de taskflow.security.cors.allowed-origins.
 * Al cambiar el valor de la propiedad (sin tocar el código) cambia qué frontend queda autorizado.
 */
@SpringBootTest(properties = "taskflow.security.cors.allowed-origins=http://localhost:4200")
@AutoConfigureMockMvc
class CorsDynamicOriginsTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void originConfiguredInPropertyIsAllowed() throws Exception {
        mockMvc.perform(options("/api/v1/tasks")
                        .header(HttpHeaders.ORIGIN, "http://localhost:4200")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"));
    }

    @Test
    void originRemovedFromPropertyIsNoLongerAllowed() throws Exception {
        mockMvc.perform(options("/api/v1/tasks")
                        .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }
}
