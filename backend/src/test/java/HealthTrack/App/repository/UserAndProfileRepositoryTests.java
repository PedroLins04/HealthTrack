package HealthTrack.App.repository;

import HealthTrack.App.domain.entity.Profile;
import HealthTrack.App.domain.entity.User;
import HealthTrack.App.domain.enums.Objective;
import HealthTrack.App.domain.enums.Sex;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserAndProfileRepositoryTests {

    private static final String EMAIL = "test@gmail.com";
    private static final LocalDate BIRTH_DATE = LocalDate.of(2004, 4, 16);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProfileRepository profileRepository;

    @Autowired
    private EntityManager entityManager;

    private User user;

    @BeforeEach
    void setUp() {
        user = userRepository.saveAndFlush(new User("Test", EMAIL, "password"));
    }

    private Profile newProfile(int heightCm) {
        return new Profile(user, BIRTH_DATE, Sex.MALE, heightCm, Objective.LOSE_WEIGHT);
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    @DisplayName("should save user and profile sharing the same UUID")
    void shouldSaveUserAndProfile() {
        profileRepository.saveAndFlush(newProfile(183));
        entityManager.clear();

        Profile found = profileRepository.findById(user.getId()).orElseThrow();

        assertThat(found.getId()).isEqualTo(user.getId());
        assertThat(found.getBirthDate()).isEqualTo(BIRTH_DATE);
        assertThat(found.getSex()).isEqualTo(Sex.MALE);
        assertThat(found.getHeightCm()).isEqualTo(183);
        assertThat(found.getObjective()).isEqualTo(Objective.LOSE_WEIGHT);
        assertThat(found.getUpdatedAt()).isNotNull();

        User foundUser = userRepository.findById(user.getId()).orElseThrow();
        assertThat(foundUser.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("should find user by email and validate the existsByEmail method")
    void shouldFindUserByEmail() {
        assertThat(userRepository.existsByEmail(EMAIL)).isTrue();
        assertThat(userRepository.existsByEmail("copy@gmail.com")).isFalse();
        assertThat(userRepository.findByEmail(EMAIL))
                .hasValueSatisfying(found -> assertThat(found.getId()).isEqualTo(user.getId()));
    }

    @Test
    @DisplayName("should reject duplicated emails (UNIQUE)")
    void shouldRejectDuplicateEmail() {
        assertThatThrownBy(() -> userRepository.saveAndFlush(
                new User("TestCopy", EMAIL, "passwordCopy"))
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("should reject non positive height (CHECK constraint)")
    void shouldRejectNonPositiveHeight() {
        assertThatThrownBy(() -> profileRepository.saveAndFlush(newProfile(0)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("should delete the profile when the user is deleted (ON DELETE CASCADE)")
    void shouldDeleteProfileWhenUserIsDeleted() {
        profileRepository.saveAndFlush(newProfile(183));
        flushAndClear();

        userRepository.deleteById(user.getId());
        flushAndClear();

        assertThat(userRepository.findById(user.getId())).isEmpty();
        assertThat(profileRepository.findById(user.getId())).isEmpty();
    }

    @Test
    @DisplayName("should refresh updatedAt when the profile is changed")
    void shouldRefreshUpdatedAtOnUpdate() throws InterruptedException {
        Profile profile = profileRepository.saveAndFlush(newProfile(183));
        Instant before = profile.getUpdatedAt();

        Thread.sleep(100);
        profile.setObjective(Objective.GAIN_WEIGHT);
        profileRepository.flush();

        assertThat(profile.getUpdatedAt()).isAfter(before);
    }
}