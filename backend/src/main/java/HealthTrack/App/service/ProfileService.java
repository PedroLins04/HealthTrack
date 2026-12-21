package HealthTrack.App.service;

import HealthTrack.App.domain.entity.Profile;
import HealthTrack.App.domain.entity.User;
import HealthTrack.App.dto.profile.ProfileRequestDTO;
import HealthTrack.App.dto.profile.ProfileResponseDTO;
import HealthTrack.App.dto.profile.ProfileUpdateDTO;
import HealthTrack.App.exception.ProfileAlreadyExistsException;
import HealthTrack.App.exception.ResourceNotFoundException;
import HealthTrack.App.mapper.ProfileMapper;
import HealthTrack.App.repository.ProfileRepository;
import HealthTrack.App.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final ProfileRepository profileRepository;
    private final UserRepository userRepository;
    private final ProfileMapper profileMapper;

    @Transactional
    public ProfileResponseDTO create(UUID userId, ProfileRequestDTO dto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        if (profileRepository.existsById(userId)) {
            throw new ProfileAlreadyExistsException(userId);
        }

        Profile profile = new Profile(
                user,
                dto.birthDate(),
                dto.sex(),
                dto.heightCm(),
                dto.objective()
        );

        return profileMapper.profileToResponse(saveAndFlushOrThrow(profile, userId));
    }

    @Transactional(readOnly = true)
    public List<ProfileResponseDTO> findAll() {
        return profileRepository.findAll().stream()
                .map(profileMapper::profileToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProfileResponseDTO findByUserId(UUID userId) {
        return profileMapper.profileToResponse(getProfileOrThrow(userId));
    }

    @Transactional
    public ProfileResponseDTO update(UUID userId, ProfileUpdateDTO updateDTO) {
        Profile profile = getProfileOrThrow(userId);

        if (updateDTO.sex() != null) {
            profile.setSex(updateDTO.sex());
        }
        if (updateDTO.heightCm() != null) {
            profile.setHeightCm(updateDTO.heightCm());
        }
        if (updateDTO.objective() != null) {
            profile.setObjective(updateDTO.objective());
        }

        return profileMapper.profileToResponse(profile);
    }

    private Profile getProfileOrThrow(UUID userId) {
        return profileRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile", userId));
    }

    private Profile saveAndFlushOrThrow(Profile profile, UUID userId) {
        try {
            return profileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException e) {
            throw new ProfileAlreadyExistsException(userId);
        }
    }
}