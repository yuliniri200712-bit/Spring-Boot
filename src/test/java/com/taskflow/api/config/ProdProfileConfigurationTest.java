package com.taskflow.api.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Sesión 6.1: el perfil "prod" (application-prod.yaml) toma puerto y credenciales de MySQL
 * desde variables de entorno, tal como las inyecta Render.
 * Aquí las variables apuntan a H2 para no depender de Aiven durante las pruebas.
 */
@SpringBootTest(properties = {
        "PORT=10000",
        "SPRING_DB_URL=jdbc:h2:mem:taskflowprod;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "SPRING_DB_USER=sa",
        "SPRING_DB_PASSWORD=",
        // Solo para la prueba: H2 en lugar del driver de MySQL definido en el perfil
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"
})
@ActiveProfiles("prod")
@AutoConfigureMockMvc
class ProdProfileConfigurationTest {

    private static final String RENDER_ORIGIN = "https://taskflow-api-prod.onrender.com";

    @Autowired
    private Environment environment;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void portAndDatabaseCredentialsComeFromEnvironmentVariables() {
        assertThat(environment.getProperty("server.port")).isEqualTo("10000");
        assertThat(environment.getProperty("spring.datasource.url"))
                .isEqualTo("jdbc:h2:mem:taskflowprod;MODE=MySQL;DB_CLOSE_DELAY=-1");
        assertThat(environment.getProperty("spring.datasource.username")).isEqualTo("sa");
        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("update");
        assertThat(environment.getProperty("spring.jpa.show-sql")).isEqualTo("false");
    }

    @Test
    void renderOriginIsAllowedByCors() throws Exception {
        mockMvc.perform(options("/api/v1/tasks")
                        .header(HttpHeaders.ORIGIN, RENDER_ORIGIN)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization, Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, RENDER_ORIGIN));
    }

    @Test
    void localFrontendIsStillAllowedAndUnknownOriginsAreRejected() throws Exception {
        mockMvc.perform(options("/api/v1/tasks")
                        .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk());

        mockMvc.perform(options("/api/v1/tasks")
                        .header(HttpHeaders.ORIGIN, "http://malicious-site.com")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void swaggerUsesHttpsUrlBehindRenderProxy() throws Exception {
        // Render recibe HTTPS y reenvía por HTTP con cabeceras X-Forwarded-*
        mockMvc.perform(get("/v3/api-docs")
                        .header("X-Forwarded-Proto", "https")
                        .header("X-Forwarded-Host", "taskflow-api-prod.onrender.com")
                        .header("X-Forwarded-Port", "443"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servers[0].url").value(RENDER_ORIGIN));
    }
}
