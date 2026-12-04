package com.taskflow.api.dto;

import com.taskflow.api.model.User;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Usuario registrado (sin la contraseña)")
public record UserResponseDTO(
        @Schema(example = "3") Long id,
        @Schema(example = "julian") String username,
        @Schema(example = "USER") String role
) {
    public static UserResponseDTO fromEntity(User user) {
        return new UserResponseDTO(user.getId(), user.getUsername(), user.getRole().name());
    }
}
