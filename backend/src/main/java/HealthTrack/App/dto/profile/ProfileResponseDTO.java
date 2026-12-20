package HealthTrack.App.dto.profile;

import HealthTrack.App.domain.enums.Objective;
import HealthTrack.App.domain.enums.Sex;

import java.util.UUID;
import java.time.LocalDate;
import java.time.Instant;

public record ProfileResponseDTO(
        UUID userId,
        LocalDate birthDate,
        Sex sex,
        int heightCm,
        Objective objective,
        Instant updatedAt
) {
}
