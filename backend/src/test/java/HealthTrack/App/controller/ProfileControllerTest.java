package HealthTrack.App.controller;

import HealthTrack.App.domain.enums.Objective;
import HealthTrack.App.domain.enums.Sex;
import HealthTrack.App.dto.profile.ProfileRequestDTO;
import HealthTrack.App.dto.profile.ProfileResponseDTO;
import HealthTrack.App.dto.profile.ProfileUpdateDTO;
import HealthTrack.App.exception.ProfileAlreadyExistsException;
import HealthTrack.App.exception.ResourceNotFoundException;
import HealthTrack.App.service.ProfileService;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = ProfileController.class)
public class ProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProfileService profileService;

    private final UUID userId = UUID.randomUUID();

    private final LocalDate birthDate = LocalDate.of(2004, 4, 16);

    private ProfileResponseDTO response() {
        return new ProfileResponseDTO(
                userId, birthDate, Sex.MALE, 183, Objective.LOSE_WEIGHT, Instant.now());
    }

    private @NonNull ProfileRequestDTO createRequestDTO() {
        return new ProfileRequestDTO(birthDate, Sex.MALE, 183, Objective.LOSE_WEIGHT);
    }

    // ---------- POST /users/{userId}/profile ----------

    @Test
    @DisplayName("POST /users/{userId}/profile: 201 with Location equal to the request URL")
    void create_success() throws Exception {
        ProfileRequestDTO request = createRequestDTO();
        when(profileService.create(eq(userId), any(ProfileRequestDTO.class))).thenReturn(response());

        mockMvc.perform(post("/users/{userId}/profile", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/users/" + userId + "/profile"))
                .andExpect(jsonPath("$.userId").value(userId.toString()))
                .andExpect(jsonPath("$.birthDate").value("2004-04-16"))
                .andExpect(jsonPath("$.heightCm").value(183))
                .andExpect(jsonPath("$.objective").value("LOSE_WEIGHT"));

        ArgumentCaptor<ProfileRequestDTO> captor = ArgumentCaptor.forClass(ProfileRequestDTO.class);
        verify(profileService).create(eq(userId), captor.capture());

        ProfileRequestDTO sent = captor.getValue();
        assertThat(sent.birthDate()).isEqualTo(birthDate);
        assertThat(sent.sex()).isEqualTo(Sex.MALE);
        assertThat(sent.heightCm()).isEqualTo(183);
        assertThat(sent.objective()).isEqualTo(Objective.LOSE_WEIGHT);
    }

    @Test
    @DisplayName("POST /users/{userId}/profile: user not found returns 404")
    void create_user_not_found() throws Exception {
        ProfileRequestDTO requestDTO = createRequestDTO();
        when(profileService.create(eq(userId), any(ProfileRequestDTO.class)))
                .thenThrow(new ResourceNotFoundException("user", userId));

        mockMvc.perform(post("/users/{userId}/profile", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /users/{userId}/profile: missing fields return 400 with the errors map")
    void create_validationFails() throws Exception {
        mockMvc.perform(post("/users/{userId}/profile", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.birthDate").exists())
                .andExpect(jsonPath("$.errors.sex").exists())
                .andExpect(jsonPath("$.errors.heightCm").exists())
                .andExpect(jsonPath("$.errors.objective").exists());

        verifyNoInteractions(profileService);
    }

    @Test
    @DisplayName("POST /users/{userId}/profile: profile already exists returns 409")
    void create_profile_already_exists() throws Exception {
        ProfileRequestDTO requestDTO = createRequestDTO();
        when(profileService.create(eq(userId), any(ProfileRequestDTO.class)))
                .thenThrow(new ProfileAlreadyExistsException(userId));

        mockMvc.perform(post("/users/{userId}/profile", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflict"));
    }

    @Test
    @DisplayName("POST /users/{userId}/profile: future birth date and negative height return 400")
    void create_invalidValues() throws Exception {
        String body = """
                { "birthDate": "2999-01-01", "sex": "MALE", "heightCm": -5, "objective": "MAINTAIN" }
                """;

        mockMvc.perform(post("/users/{userId}/profile", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.birthDate").exists())
                .andExpect(jsonPath("$.errors.heightCm").exists());

        verifyNoInteractions(profileService);
    }

    @Test
    @DisplayName("POST /users/{userId}/profile: non-ISO date returns 400 Malformed request")
    void create_invalidDateFormat() throws Exception {
        String body = """
                { "birthDate": "04/16/2004", "sex": "MALE", "heightCm": 183, "objective": "MAINTAIN" }
                """;

        mockMvc.perform(post("/users/{userId}/profile", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Malformed request"));

        verifyNoInteractions(profileService);
    }

    @Test
    @DisplayName("POST /users/{userId}/profile: Unknown Enum value returns 400 Malformed request")
    void create_invalidEnum() throws Exception {
        String body = """
                {"birthDate": "2004-04-16", "sex": "X", "heightCm": 170, "objective": "MAINTAIN"}
                """;

        mockMvc.perform(post("/users/{userId}/profile", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Malformed request"));

        verifyNoInteractions(profileService);
    }

    @Test
    @DisplayName("POST /users/{userId}/profile: Invalid UUID in the path returns 400")
    void create_invalidUUID() throws Exception {
        mockMvc.perform(post("/users/{userId}/profile", "abc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid parameter"));

        verifyNoInteractions(profileService);
    }

    // ---------- GET /profiles ----------

    @Test
    @DisplayName("GET /profiles: 200 with the list")
    void findAll() throws Exception {
        when(profileService.findAll()).thenReturn(List.of(response()));

        mockMvc.perform(get("/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].userId").value(userId.toString()));
    }

    // ---------- GET /users/{userId}/profile ----------

    @Test
    @DisplayName("GET /users/{userId}/profile: 200 when found")
    void findByUserId_found() throws Exception {
        when(profileService.findByUserId(userId)).thenReturn(response());

        mockMvc.perform(get("/users/{userId}/profile", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sex").value("MALE"))
                .andExpect(jsonPath("$.heightCm").value(183));
    }

    @Test
    @DisplayName("GET /users/{userId}/profile: 404 when not found")
    void findByUserId_notFound() throws Exception {
        when(profileService.findByUserId(userId))
                .thenThrow(new ResourceNotFoundException("user", userId));

        mockMvc.perform(get("/users/{userId}/profile", userId))
                .andExpect(status().isNotFound());
    }

    // ---------- PATCH /users/{userId}/profile ----------

    @Test
    @DisplayName("PATCH /users/{userId}/profile: 200 with updated profile")
    void updateProfile_success() throws Exception {
        ProfileUpdateDTO updateDTO = new ProfileUpdateDTO(null, 190, null);
        when(profileService.update(eq(userId), any(ProfileUpdateDTO.class)))
                .thenReturn(new ProfileResponseDTO(userId, birthDate, Sex.MALE, 190,
                        Objective.LOSE_WEIGHT, Instant.now()));

        mockMvc.perform(patch("/users/{userId}/profile", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.heightCm").value(190));

        ArgumentCaptor<ProfileUpdateDTO> captor = ArgumentCaptor.forClass(ProfileUpdateDTO.class);
        verify(profileService).update(eq(userId), captor.capture());
        assertThat(captor.getValue().heightCm()).isEqualTo(190);
    }

    @Test
    @DisplayName("PATCH /users/{userId}/profile: 400 when non-positive height")
    void updateProfile_invalidHeight() throws Exception {
        mockMvc.perform(patch("/users/{userId}/profile", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "heightCm": -5 }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.heightCm").exists());

        verifyNoInteractions(profileService);
    }

    @Test
    @DisplayName("PATCH /users/{userId}/profile: 404 when profile does not exist")
    void updateProfile_notFound() throws Exception {
        when(profileService.update(eq(userId), any(ProfileUpdateDTO.class)))
                .thenThrow(new ResourceNotFoundException("profile", userId));

        mockMvc.perform(patch("/users/{userId}/profile", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"sex\": \"FEMALE\" }"))
                .andExpect(status().isNotFound());
    }
}
