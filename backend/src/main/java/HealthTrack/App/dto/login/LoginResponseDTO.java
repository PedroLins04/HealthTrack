package HealthTrack.App.dto.login;

public record LoginResponseDTO(
        String accessToken,
        String tokenType,
        long expiresIn
) {
}
