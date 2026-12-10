package com.taskflow.api.config;

import com.taskflow.api.security.JsonAccessDeniedHandler;
import com.taskflow.api.security.JsonAuthenticationEntryPoint;
import com.taskflow.api.security.JwtAuthenticationFilter;
import com.taskflow.api.security.JwtProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Reto 5.1 - Consigna 2: cadena de filtros de Spring Security.
 * Reto 5.2: configuración global de CORS.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // Reto 5.2 - Consigna 1: orígenes permitidos leídos dinámicamente desde application.yaml
    @Value("${taskflow.security.cors.allowed-origins}")
    private List<String> allowedOrigins;

    private final JwtProvider jwtProvider;
    private final JsonAuthenticationEntryPoint authenticationEntryPoint;
    private final JsonAccessDeniedHandler accessDeniedHandler;

    public SecurityConfig(JwtProvider jwtProvider,
                          JsonAuthenticationEntryPoint authenticationEntryPoint,
                          JsonAccessDeniedHandler accessDeniedHandler) {
        this.jwtProvider = jwtProvider;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    /**
     * Cifrado de contraseñas con BCrypt (hash con sal; no se puede revertir).
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Reto 5.2: CORS global con la configuración de corsConfigurationSource()
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                // Deshabilitar CSRF (API REST sin estado)
                .csrf(AbstractHttpConfigurer::disable)
                // Política de sesión STATELESS: no se crean sesiones HTTP
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Libre acceso a la autenticación y a la documentación Swagger
                        .requestMatchers(
                                "/api/v1/auth/**",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html"
                        ).permitAll()
                        // Roles: solo ADMIN y DEV tienen acceso a tareas (USER recibe 403 Forbidden)
                        .requestMatchers("/api/v1/tasks/**").hasAnyRole("ADMIN", "DEV")
                        // Solo ADMIN puede eliminar (categorías) y crear categorías
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/categories/**").hasRole("ADMIN")
                        // Cualquier otra ruta exige autenticación (ADMIN o USER): categorías (GET), stats, health
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex
                        // Sin token (o con token inválido/expirado) responder 401 Unauthorized con cuerpo JSON,
                        // como pide la Consigna 3 (por defecto Spring Security 6 respondería 403)
                        .authenticationEntryPoint(authenticationEntryPoint)
                        // Token válido pero sin el rol necesario: 403 Forbidden con cuerpo JSON (ErrorResponseDTO)
                        .accessDeniedHandler(accessDeniedHandler))
                // Registrar el filtro JWT antes de UsernamePasswordAuthenticationFilter
                .addFilterBefore(new JwtAuthenticationFilter(jwtProvider), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * Reto 5.2: política CORS. Solo los orígenes de taskflow.security.cors.allowed-origins
     * reciben las cabeceras Access-Control-*; las peticiones preflight (OPTIONS) se responden
     * sin exigir token JWT.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        // Sesión 6.1: patrones para aceptar comodines como https://*.onrender.com (perfil prod).
        // Un origen exacto (http://localhost:3000) se sigue comparando igual que antes.
        configuration.setAllowedOriginPatterns(allowedOrigins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Requested-With"));
        configuration.setExposedHeaders(List.of("Authorization", "Location"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
