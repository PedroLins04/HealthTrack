package HealthTrack.App.dto.login;

import java.util.UUID;

public record LoginResponseDTO(
        String accessToken,
        String tokenType,
        long expiresIn,
        UUID userid
) {
}
