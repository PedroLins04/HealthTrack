package HealthTrack.App.service;

import HealthTrack.App.domain.entity.User;
import HealthTrack.App.dto.user.UserRequestDTO;
import HealthTrack.App.dto.user.UserResponseDTO;
import HealthTrack.App.dto.user.UserUpdateDTO;
import HealthTrack.App.exception.EmailAlreadyExistsException;
import HealthTrack.App.exception.ResourceNotFoundException;
import HealthTrack.App.mapper.UserMapper;
import HealthTrack.App.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Transactional
    public UserResponseDTO create(UserRequestDTO requestDTO) {
        String email = normalizeEmail(requestDTO.email());

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException(email);
        }

        // TODO: replace requestDTO.password() with passwordEncoder.encode(requestDTO.password()) when Spring Security is configured
        User user = new User(requestDTO.name(), email, requestDTO.password());

        return userMapper.userToResponse(saveAndFlushOrThrow(user, email));
    }

    @Transactional(readOnly = true)
    public List<UserResponseDTO> findAll() {
        return userRepository.findAll().stream()
                .map(userMapper::userToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponseDTO findById(UUID id) {
        return userMapper.userToResponse(getUserOrThrow(id));
    }

    @Transactional
    public UserResponseDTO update(UUID id, UserUpdateDTO updateDTO) {
        User user = getUserOrThrow(id);

        if (updateDTO.name() != null) {
            user.setName(updateDTO.name());
        }

        String newEmail = null;
        if (updateDTO.email() != null) {
            newEmail = normalizeEmail(updateDTO.email());
            if (!newEmail.equals(user.getEmail())) {
                if (userRepository.existsByEmail(newEmail)) {
                    throw new EmailAlreadyExistsException(newEmail);
                }
                user.setEmail(newEmail);
            }
        }

        if (updateDTO.password() != null) {
            // TODO: replace updateDTO.password() with passwordEncoder.encode(updateDTO.password()) when Spring Security is configured
            user.setPasswordHash(updateDTO.password());
        }

        return userMapper.userToResponse(saveAndFlushOrThrow(user, user.getEmail()));
    }

    @Transactional
    public void delete(UUID id) {
        userRepository.delete(getUserOrThrow(id));
    }

    private User getUserOrThrow(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private User saveAndFlushOrThrow(User user, String email) {
        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new EmailAlreadyExistsException(email);
        }
    }
}