package HealthTrack.App.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserRequestDTO(
        @NotBlank(message = "Enter a name")
        @Size(max = 255)
        String name,

        @NotBlank(message = "Enter an email address")
        @Email(message = "Enter a valid email address")
        @Size(max = 255)
        String email,

        @NotBlank(message = "Enter a password")
        @Size(min = 6, message = "The password must have at least 6 characters")
        String password
) {
}