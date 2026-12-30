package HealthTrack.App.controller;

import HealthTrack.App.dto.profile.ProfileRequestDTO;
import HealthTrack.App.dto.profile.ProfileResponseDTO;
import HealthTrack.App.dto.profile.ProfileUpdateDTO;
import HealthTrack.App.service.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @PostMapping("/users/{userId}/profile")
    @PreAuthorize("#userId.toString() == authentication.name")
    public ResponseEntity<ProfileResponseDTO> create(@PathVariable UUID userId,
                                                     @RequestBody @Valid ProfileRequestDTO requestDTO) {
        ProfileResponseDTO responseDTO = profileService.create(userId, requestDTO);

        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri().build().toUri();
        return ResponseEntity.created(location).body(responseDTO);
    }

    @GetMapping("/users/{userId}/profile")
    @PreAuthorize("#userId.toString() == authentication.name")
    public ResponseEntity<ProfileResponseDTO> findByUserId(@PathVariable UUID userId) {
        return ResponseEntity.ok(profileService.findByUserId(userId));
    }

    @PatchMapping("/users/{userId}/profile")
    @PreAuthorize("#userId.toString() == authentication.name")
    public ResponseEntity<ProfileResponseDTO> update(@PathVariable UUID userId,
                                                     @RequestBody @Valid ProfileUpdateDTO updateDTO) {
        return ResponseEntity.ok(profileService.update(userId, updateDTO));
    }
}
