package HealthTrack.App.service;

import HealthTrack.App.domain.entity.User;
import HealthTrack.App.dto.login.LoginRequestDTO;
import HealthTrack.App.dto.login.LoginResponseDTO;
import HealthTrack.App.exception.InvalidCredentialsException;
import HealthTrack.App.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    @Transactional(readOnly = true)
    public LoginResponseDTO login(LoginRequestDTO loginRequestDTO) {

        String email = loginRequestDTO.email().trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(email).orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(loginRequestDTO.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        return tokenService.generate(user);
    }

}
