package HealthTrack.App.dto.profile;

import HealthTrack.App.domain.enums.Objective;
import HealthTrack.App.domain.enums.Sex;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public record ProfileRequestDTO(
        @NotNull(message = "Enter a birth date")
        @Past(message = "birth date must be in the past")
        LocalDate birthDate,

        @NotNull(message = "Choose a sex")
        Sex sex,

        @NotNull(message = "Enter a height in centimeters")
        @Positive(message = "The height must be greater than zero")
        Integer heightCm,

        @NotNull(message = "Choose an objective")
        Objective objective
) {
}
