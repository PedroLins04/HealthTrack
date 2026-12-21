package HealthTrack.App.service;

import HealthTrack.App.domain.entity.Profile;
import HealthTrack.App.domain.entity.User;
import HealthTrack.App.domain.enums.Objective;
import HealthTrack.App.domain.enums.Sex;
import HealthTrack.App.dto.profile.ProfileRequestDTO;
import HealthTrack.App.dto.profile.ProfileResponseDTO;
import HealthTrack.App.dto.profile.ProfileUpdateDTO;
import HealthTrack.App.exception.ProfileAlreadyExistsException;
import HealthTrack.App.exception.ResourceNotFoundException;
import HealthTrack.App.mapper.ProfileMapper;
import HealthTrack.App.repository.ProfileRepository;
import HealthTrack.App.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock
    private ProfileRepository profileRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProfileMapper profileMapper;

    @InjectMocks
    private ProfileService profileService;

    private final UUID userId = UUID.randomUUID();
    private final LocalDate birthDate = LocalDate.of(2004, 4, 16);

    private User newUser() {
        return new User("Pedro", "pedro@x.com", "p");
    }

    private Profile newProfile() {
        return new Profile(newUser(), birthDate, Sex.MALE, 175, Objective.MAINTAIN);
    }

    private ProfileResponseDTO responseFor(Profile p) {
        return new ProfileResponseDTO(
                userId, p.getBirthDate(), p.getSex(), p.getHeightCm(), p.getObjective(), Instant.now());
    }

    // fake Mapper
    private void stubMapper() {
        when(profileMapper.profileToResponse(any(Profile.class)))
                .thenAnswer(inv -> responseFor(inv.getArgument(0)));
    }

    // ---------- create ----------

    @Test
    @DisplayName("create: saves a profile linked to the user with the DTO data")
    void create_success() {
        User user = newUser();
        ProfileRequestDTO request =
                new ProfileRequestDTO(birthDate, Sex.MALE, 175, Objective.LOSE_WEIGHT);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(profileRepository.existsById(userId)).thenReturn(false);
        when(profileRepository.saveAndFlush(any(Profile.class))).thenAnswer(inv -> inv.getArgument(0));
        stubMapper();

        profileService.create(userId, request);

        ArgumentCaptor<Profile> captor = ArgumentCaptor.forClass(Profile.class);
        verify(profileRepository).saveAndFlush(captor.capture());
        Profile saved = captor.getValue();
        assertThat(saved.getUser()).isSameAs(user);
        assertThat(saved.getBirthDate()).isEqualTo(birthDate);
        assertThat(saved.getSex()).isEqualTo(Sex.MALE);
        assertThat(saved.getHeightCm()).isEqualTo(175);
        assertThat(saved.getObjective()).isEqualTo(Objective.LOSE_WEIGHT);
    }

    @Test
    @DisplayName("create: user not found throws ResourceNotFoundException")
    void create_userNotFound() {
        ProfileRequestDTO request =
                new ProfileRequestDTO(birthDate, Sex.MALE, 175, Objective.MAINTAIN);
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> profileService.create(userId, request))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(profileRepository, never()).existsById(any());
        verify(profileRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("create: profile already exists throws ProfileAlreadyExistsException")
    void create_profileAlreadyExists() {
        ProfileRequestDTO request =
                new ProfileRequestDTO(birthDate, Sex.MALE, 175, Objective.MAINTAIN);
        when(userRepository.findById(userId)).thenReturn(Optional.of(newUser()));
        when(profileRepository.existsById(userId)).thenReturn(true);

        assertThatThrownBy(() -> profileService.create(userId, request))
                .isInstanceOf(ProfileAlreadyExistsException.class);

        verify(profileRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("create: translates DataIntegrityViolationException (race condition) into ProfileAlreadyExistsException")
    void create_translatesDataIntegrityViolation() {
        ProfileRequestDTO request =
                new ProfileRequestDTO(birthDate, Sex.MALE, 175, Objective.MAINTAIN);
        when(userRepository.findById(userId)).thenReturn(Optional.of(newUser()));
        when(profileRepository.existsById(userId)).thenReturn(false);
        when(profileRepository.saveAndFlush(any(Profile.class)))
                .thenThrow(new DataIntegrityViolationException("pk violation"));

        assertThatThrownBy(() -> profileService.create(userId, request))
                .isInstanceOf(ProfileAlreadyExistsException.class);
    }

    // ---------- findAll / findByUserId ----------

    @Test
    @DisplayName("findAll: maps all profiles")
    void findAll_mapsAll() {
        Profile p1 = new Profile(newUser(), birthDate, Sex.MALE, 170, Objective.MAINTAIN);
        Profile p2 = new Profile(newUser(), birthDate, Sex.FEMALE, 160, Objective.GAIN_WEIGHT);
        when(profileRepository.findAll()).thenReturn(List.of(p1, p2));
        when(profileMapper.profileToResponse(same(p1))).thenReturn(responseFor(p1));
        when(profileMapper.profileToResponse(same(p2))).thenReturn(responseFor(p2));

        List<ProfileResponseDTO> result = profileService.findAll();

        assertThat(result).extracting(ProfileResponseDTO::heightCm)
                .containsExactly(170, 160);
    }

    @Test
    @DisplayName("findAll: empty list returns empty list")
    void findAll_empty() {
        when(profileRepository.findAll()).thenReturn(List.of());

        assertThat(profileService.findAll()).isEmpty();
    }

    @Test
    @DisplayName("findByUserId: returns the profile when it exists")
    void findByUserId_found() {
        Profile profile = newProfile();
        when(profileRepository.findById(userId)).thenReturn(Optional.of(profile));
        stubMapper();

        ProfileResponseDTO result = profileService.findByUserId(userId);

        assertThat(result.heightCm()).isEqualTo(175);
        assertThat(result.sex()).isEqualTo(Sex.MALE);
    }

    @Test
    @DisplayName("findByUserId: throws ResourceNotFoundException")
    void findByUserId_notFound() {
        when(profileRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> profileService.findByUserId(userId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- update ----------

    @Test
    @DisplayName("update: only sex changes, the rest stays the same")
    void update_onlySex() {
        Profile profile = newProfile();
        when(profileRepository.findById(userId)).thenReturn(Optional.of(profile));
        stubMapper();

        profileService.update(userId, new ProfileUpdateDTO(Sex.FEMALE, null, null));

        assertThat(profile.getSex()).isEqualTo(Sex.FEMALE);
        assertThat(profile.getHeightCm()).isEqualTo(175);
        assertThat(profile.getObjective()).isEqualTo(Objective.MAINTAIN);
    }

    @Test
    @DisplayName("update: only height changes, the rest stays the same")
    void update_onlyHeight() {
        Profile profile = newProfile();
        when(profileRepository.findById(userId)).thenReturn(Optional.of(profile));
        stubMapper();

        profileService.update(userId, new ProfileUpdateDTO(null, 180, null));

        assertThat(profile.getHeightCm()).isEqualTo(180);
        assertThat(profile.getSex()).isEqualTo(Sex.MALE);
        assertThat(profile.getObjective()).isEqualTo(Objective.MAINTAIN);
    }

    @Test
    @DisplayName("update: only objective changes, the rest stays the same")
    void update_onlyObjective() {
        Profile profile = newProfile();
        when(profileRepository.findById(userId)).thenReturn(Optional.of(profile));
        stubMapper();

        profileService.update(userId, new ProfileUpdateDTO(null, null, Objective.GAIN_WEIGHT));

        assertThat(profile.getObjective()).isEqualTo(Objective.GAIN_WEIGHT);
        assertThat(profile.getSex()).isEqualTo(Sex.MALE);
        assertThat(profile.getHeightCm()).isEqualTo(175);
    }

    @Test
    @DisplayName("update: all fields null changes nothing")
    void update_allNull() {
        Profile profile = newProfile();
        when(profileRepository.findById(userId)).thenReturn(Optional.of(profile));
        stubMapper();

        profileService.update(userId, new ProfileUpdateDTO(null, null, null));

        assertThat(profile.getSex()).isEqualTo(Sex.MALE);
        assertThat(profile.getHeightCm()).isEqualTo(175);
        assertThat(profile.getObjective()).isEqualTo(Objective.MAINTAIN);
    }

    @Test
    @DisplayName("update: all fields are updated when provided")
    void update_allFields() {
        Profile profile = newProfile();
        when(profileRepository.findById(userId)).thenReturn(Optional.of(profile));
        stubMapper();

        profileService.update(userId, new ProfileUpdateDTO(Sex.FEMALE, 165, Objective.LOSE_WEIGHT));

        assertThat(profile.getSex()).isEqualTo(Sex.FEMALE);
        assertThat(profile.getHeightCm()).isEqualTo(165);
        assertThat(profile.getObjective()).isEqualTo(Objective.LOSE_WEIGHT);
    }

    @Test
    @DisplayName("update: profile not found throws ResourceNotFoundException")
    void update_notFound() {
        when(profileRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> profileService.update(userId, new ProfileUpdateDTO(Sex.MALE, null, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}