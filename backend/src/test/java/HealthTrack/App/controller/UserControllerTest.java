package HealthTrack.App.controller;

import HealthTrack.App.dto.user.UserRequestDTO;
import HealthTrack.App.dto.user.UserResponseDTO;
import HealthTrack.App.dto.user.UserUpdateDTO;
import HealthTrack.App.exception.EmailAlreadyExistsException;
import HealthTrack.App.exception.ResourceNotFoundException;
import HealthTrack.App.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    private final UUID id = UUID.randomUUID();

    private UserResponseDTO response() {
        return new UserResponseDTO(id, "Test", "test@x.com", Instant.parse("2026-12-22T15:00:00Z"));
    }

    // ---------- POST /users ----------

    @Test
    @DisplayName("POST /users: 201 with Location header and body")
    void create_success() throws Exception {
        UserRequestDTO request = new UserRequestDTO("Test", "test@x.com", "123456");
        when(userService.create(any(UserRequestDTO.class))).thenReturn(response());

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/users/" + id))
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.email").value("test@x.com"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    @DisplayName("POST /users: invalid body returns 400 with the errors map")
    void create_validationFails() throws Exception {
        String body = """
                { "name": "", "email": "not-an-email", "password": "123" }
                """;

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());

        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("POST /users: malformed JSON returns 400")
    void create_malformedJson() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ invalid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Malformed request"));
    }

    @Test
    @DisplayName("POST /users: duplicate email returns 409")
    void create_emailAlreadyExists() throws Exception {
        UserRequestDTO request = new UserRequestDTO("Test", "test@x.com", "123456");
        when(userService.create(any(UserRequestDTO.class)))
                .thenThrow(new EmailAlreadyExistsException("test@x.com"));

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflict"));
    }

    // ---------- GET /users ----------

    @Test
    @DisplayName("GET /users: 200 with the list")
    void findAll() throws Exception {
        when(userService.findAll()).thenReturn(List.of(response()));

        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value("test@x.com"));
    }

    @Test
    @DisplayName("GET /users: 200 with an empty list")
    void findAll_empty() throws Exception {
        when(userService.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ---------- GET /users/{id} ----------

    @Test
    @DisplayName("GET /users/{id}: 200 when found")
    void findById_found() throws Exception {
        when(userService.findById(id)).thenReturn(response());

        mockMvc.perform(get("/users/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.name").value("Test"));
    }

    @Test
    @DisplayName("GET /users/{id}: 404 when not found")
    void findById_notFound() throws Exception {
        when(userService.findById(id)).thenThrow(new ResourceNotFoundException("User", id));

        mockMvc.perform(get("/users/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource not found"));
    }

    @Test
    @DisplayName("GET /users/{id}: invalid UUID returns 400")
    void findById_invalidUuid() throws Exception {
        mockMvc.perform(get("/users/{id}", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid parameter"));

        verifyNoInteractions(userService);
    }

    // ---------- PATCH /users/{id} ----------

    @Test
    @DisplayName("PATCH /users/{id}: 200 with the updated user")
    void update_success() throws Exception {
        UserUpdateDTO request = new UserUpdateDTO("New Name", null, null);
        when(userService.update(eq(id), any(UserUpdateDTO.class)))
                .thenReturn(new UserResponseDTO(id, "New Name", "test@x.com", Instant.now()));

        mockMvc.perform(patch("/users/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("New Name"))
                .andExpect(jsonPath("$.email").value("test@x.com"));
    }

    @Test
    @DisplayName("PATCH /users/{id}: 404 when user does not exist")
    void update_notFound() throws Exception {
        when(userService.update(eq(id), any(UserUpdateDTO.class)))
                .thenThrow(new ResourceNotFoundException("User", id));

        mockMvc.perform(patch("/users/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"name\": \"X\" }"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PATCH /users/{id}: duplicate email returns 409")
    void update_emailAlreadyExists() throws Exception {
        when(userService.update(eq(id), any(UserUpdateDTO.class)))
                .thenThrow(new EmailAlreadyExistsException("other@x.com"));

        mockMvc.perform(patch("/users/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"email\": \"other@x.com\" }"))
                .andExpect(status().isConflict());
    }

    // ---------- DELETE /users/{id} ----------

    @Test
    @DisplayName("DELETE /users/{id}: 204 with no body")
    void delete_success() throws Exception {
        mockMvc.perform(delete("/users/{id}", id))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(userService).delete(id);
    }

    @Test
    @DisplayName("DELETE /users/{id}: 404 when user does not exist")
    void delete_notFound() throws Exception {
        doThrow(new ResourceNotFoundException("User", id)).when(userService).delete(id);

        mockMvc.perform(delete("/users/{id}", id))
                .andExpect(status().isNotFound());
    }
}