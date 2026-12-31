package HealthTrack.App.service;

import HealthTrack.App.domain.entity.User;
import HealthTrack.App.dto.login.LoginRequestDTO;
import HealthTrack.App.dto.login.LoginResponseDTO;
import HealthTrack.App.exception.InvalidCredentialsException;
import HealthTrack.App.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TokenService tokenService;

    @InjectMocks
    private AuthService authService;

    private final User user = new User("Test", "test@gmail.com", "hashed");
    private final LoginResponseDTO token =
            new LoginResponseDTO("Bearer", "Jwt", 3600, UUID.randomUUID());

    @Test
    @DisplayName("Login: valid credentials return the token (email is normalized)")
    void login_success() {
        when(userRepository.findByEmail("test@gmail.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("123456", "hashed")).thenReturn(true);
        when(tokenService.generate(user)).thenReturn(token);

        LoginResponseDTO responseDTO = authService.login(new LoginRequestDTO(" TEST@GMAIL.COM ", "123456"));

        assertThat(responseDTO).isSameAs(token);
    }

    @Test
    @DisplayName("Login: unknown email throws InvalidCredentialsException")
    void login_unknown_email() {
        when(userRepository.findByEmail("test@gmail.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequestDTO("test@gmail.com", "123456")))
                .isInstanceOf(InvalidCredentialsException.class);

        verifyNoInteractions(passwordEncoder, tokenService);
    }

    @Test
    @DisplayName("Login: wrong password throws InvalidCredentialsException and issues no token")
    void login_wrong_password() {
        when(userRepository.findByEmail("test@gmail.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequestDTO("test@gmail.com", "wrong")))
                .isInstanceOf(InvalidCredentialsException.class);

        verifyNoInteractions(tokenService);
    }

}
