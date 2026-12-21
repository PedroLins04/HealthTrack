package HealthTrack.App.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UserUpdateDTO(
        @Size(min = 1, max = 255, message = "Name must not be blank")
        String name,

        @Email(message = "Enter a valid email address")
        @Size(max = 255)
        String email,

        @Size(min = 6, message = "The password must have at least 6 characters")
        String password
) {
}
