package HealthTrack.App.dto.profile;

import HealthTrack.App.domain.enums.Objective;
import HealthTrack.App.domain.enums.Sex;
import jakarta.validation.constraints.Positive;

public record ProfileUpdateDTO(
        Sex sex,
        @Positive Integer heightCm,
        Objective objective
) {
}
