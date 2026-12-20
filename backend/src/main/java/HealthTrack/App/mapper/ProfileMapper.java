package HealthTrack.App.mapper;

import HealthTrack.App.domain.entity.Profile;
import HealthTrack.App.dto.profile.ProfileResponseDTO;
import org.springframework.stereotype.Component;

@Component
public class ProfileMapper {

    public ProfileResponseDTO profileToResponse(Profile profile) {
        return new ProfileResponseDTO(
                profile.getId(),
                profile.getBirthDate(),
                profile.getSex(),
                profile.getHeightCm(),
                profile.getObjective(),
                profile.getUpdatedAt()
        );
    }
}
