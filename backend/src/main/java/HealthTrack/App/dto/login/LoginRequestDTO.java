package HealthTrack.App.dto.login;

import jakarta.validation.constraints.NotBlank;

public record LoginRequestDTO(
        @NotBlank(message = "Enter your email address")
        String email,
        @NotBlank(message = "Enter your password")
        String password
) {
}
