package HealthTrack.App.service;

import HealthTrack.App.domain.entity.User;
import HealthTrack.App.dto.user.UserRequestDTO;
import HealthTrack.App.dto.user.UserResponseDTO;
import HealthTrack.App.dto.user.UserUpdateDTO;
import HealthTrack.App.exception.EmailAlreadyExistsException;
import HealthTrack.App.exception.ResourceNotFoundException;
import HealthTrack.App.mapper.UserMapper;
import HealthTrack.App.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private final UUID id = UUID.randomUUID();

    private UserResponseDTO responseFor(String name, String email) {
        return new UserResponseDTO(id, name, email, Instant.now());
    }

    // ---------- create ----------

    @Test
    @DisplayName("create: normalizes email (trim + lowercase) and encodes password")
    void create_normalizesEmail() {
        UserRequestDTO request = new UserRequestDTO("Pedro", "  Pedro@X.COM  ", "123456");
        when(userRepository.existsByEmail("pedro@x.com")).thenReturn(false);
        when(passwordEncoder.encode("123456")).thenReturn("hashed-123456");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userMapper.userToResponse(any(User.class)))
                .thenReturn(responseFor("Pedro", "pedro@x.com"));

        UserResponseDTO result = userService.create(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("pedro@x.com");
        assertThat(captor.getValue().getName()).isEqualTo("Pedro");
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("hashed-123456");
        assertThat(result.email()).isEqualTo("pedro@x.com");
    }

    @Test
    @DisplayName("create: EmailAlreadyExistsException")
    void create_emailAlreadyExists() {
        UserRequestDTO request = new UserRequestDTO("Pedro", "pedro@x.com", "123456");
        when(userRepository.existsByEmail("pedro@x.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.create(request))
                .isInstanceOf(EmailAlreadyExistsException.class);

        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("create: translates DataIntegrityViolationException (race condition) with EmailAlreadyExistsException")
    void create_translatesDataIntegrityViolation() {
        UserRequestDTO request = new UserRequestDTO("Pedro", "pedro@x.com", "123456");
        when(userRepository.existsByEmail("pedro@x.com")).thenReturn(false);
        when(passwordEncoder.encode("123456")).thenReturn("hashed-123456");
        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(new DataIntegrityViolationException("unique violation"));

        assertThatThrownBy(() -> userService.create(request))
                .isInstanceOf(EmailAlreadyExistsException.class);
    }

    // ---------- findAll / findById ----------

    @Test
    @DisplayName("findAll: find all Users")
    void findAll_mapsAll() {
        User u1 = new User("A", "a@x.com", "p");
        User u2 = new User("B", "b@x.com", "p");
        when(userRepository.findAll()).thenReturn(List.of(u1, u2));
        when(userMapper.userToResponse(same(u1))).thenReturn(responseFor("A", "a@x.com"));
        when(userMapper.userToResponse(same(u2))).thenReturn(responseFor("B", "b@x.com"));

        List<UserResponseDTO> result = userService.findAll();

        assertThat(result).extracting(UserResponseDTO::email)
                .containsExactly("a@x.com", "b@x.com");
    }

    @Test
    @DisplayName("find User by Id")
    void findById_found() {
        User user = new User("Pedro", "pedro@x.com", "p");
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        when(userMapper.userToResponse(user)).thenReturn(responseFor("Pedro", "pedro@x.com"));

        assertThat(userService.findById(id).email()).isEqualTo("pedro@x.com");
    }

    @Test
    @DisplayName("findById: throws ResourceNotFoundException")
    void findById_notFound() {
        when(userRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.findById(id))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- update ----------

    @Test
    @DisplayName("update: update without a new email doesn't affect the original address")
    void update_withoutEmail_keepsCurrentEmail() {
        User user = new User("Pedro", "pedro@x.com", "old");
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userMapper.userToResponse(any(User.class)))
                .thenReturn(responseFor("New Name", "pedro@x.com"));

        userService.update(id, new UserUpdateDTO("New Name", null, null));

        assertThat(user.getName()).isEqualTo("New Name");
        assertThat(user.getEmail()).isEqualTo("pedro@x.com");
        assertThat(user.getPasswordHash()).isEqualTo("old");
        verify(userRepository, never()).existsByEmail(anyString());
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    @DisplayName("update: same email with different case does not hit the database")
    void update_sameEmailDifferentCase_doesNotQuery() {
        User user = new User("Pedro", "pedro@x.com", "p");
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userMapper.userToResponse(any(User.class)))
                .thenReturn(responseFor("Pedro", "pedro@x.com"));

        userService.update(id, new UserUpdateDTO(null, "  PEDRO@x.com ", null));

        assertThat(user.getEmail()).isEqualTo("pedro@x.com");
        verify(userRepository, never()).existsByEmail(anyString());
    }

    @Test
    @DisplayName("update: available email address")
    void update_newEmail_isNormalizedAndSaved() {
        User user = new User("Pedro", "pedro@x.com", "p");
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("new@x.com")).thenReturn(false);
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userMapper.userToResponse(any(User.class)))
                .thenReturn(responseFor("Pedro", "new@x.com"));

        userService.update(id, new UserUpdateDTO(null, " New@X.com ", null));

        assertThat(user.getEmail()).isEqualTo("new@x.com");
    }

    @Test
    @DisplayName("update: email already in use should not be saved")
    void update_newEmailAlreadyExists() {
        User user = new User("Pedro", "pedro@x.com", "p");
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("outro@x.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.update(id, new UserUpdateDTO(null, "outro@x.com", null)))
                .isInstanceOf(EmailAlreadyExistsException.class);

        assertThat(user.getEmail()).isEqualTo("pedro@x.com");
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("update: encodes and updates password")
    void update_password() {
        User user = new User("Pedro", "pedro@x.com", "old");
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("newpass")).thenReturn("hashed-newpass");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userMapper.userToResponse(any(User.class)))
                .thenReturn(responseFor("Pedro", "pedro@x.com"));

        userService.update(id, new UserUpdateDTO(null, null, "newpass"));

        assertThat(user.getPasswordHash()).isEqualTo("hashed-newpass");
    }

    @Test
    @DisplayName("update: User ResourceNotFoundException")
    void update_userNotFound() {
        when(userRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.update(id, new UserUpdateDTO("X", null, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("update: translates DataIntegrityViolationException with EmailAlreadyExistsException")
    void update_translatesDataIntegrityViolation() {
        User user = new User("Pedro", "pedro@x.com", "p");
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("new@x.com")).thenReturn(false);
        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(new DataIntegrityViolationException("unique violation"));

        assertThatThrownBy(() -> userService.update(id, new UserUpdateDTO(null, "new@x.com", null)))
                .isInstanceOf(EmailAlreadyExistsException.class);
    }

    // ---------- delete ----------

    @Test
    @DisplayName("delete: existing user")
    void delete_found() {
        User user = new User("Pedro", "pedro@x.com", "p");
        when(userRepository.findById(id)).thenReturn(Optional.of(user));

        userService.delete(id);

        verify(userRepository).delete(user);
    }

    @Test
    @DisplayName("delete: Resource not found (User)")
    void delete_notFound() {
        when(userRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.delete(id))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(userRepository, never()).delete(any());
    }
}