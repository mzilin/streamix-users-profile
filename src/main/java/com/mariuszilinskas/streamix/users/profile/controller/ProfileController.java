package com.mariuszilinskas.streamix.users.profile.controller;

import com.mariuszilinskas.streamix.users.profile.dto.CreateUserProfileRequest;
import com.mariuszilinskas.streamix.users.profile.model.Profile;
import com.mariuszilinskas.streamix.users.profile.service.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

import static com.mariuszilinskas.streamix.users.profile.util.ProfileUtils.USER_ID_HEADER;

/**
 * REST controller for managing user profiles.
 */
@RestController
@RequestMapping("/profiles")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @PostMapping
    public ResponseEntity<Profile> createUserProfile(
            @RequestHeader(USER_ID_HEADER) UUID userId,
            @Valid @RequestBody CreateUserProfileRequest request
    ) {
        Profile response = profileService.createUserProfile(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<Profile>> getAllUserProfiles(
            @RequestHeader(USER_ID_HEADER) UUID userId
    ) {
        List<Profile> response = profileService.getAllUserProfiles(userId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{profileId}")
    public ResponseEntity<Profile> getUserProfile(
            @RequestHeader(USER_ID_HEADER) UUID userId,
            @PathVariable UUID profileId
    ) {
        Profile response = profileService.getUserProfile(userId, profileId);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{profileId}")
    public ResponseEntity<Profile> updateUserProfile(
            @RequestHeader(USER_ID_HEADER) UUID userId,
            @PathVariable UUID profileId,
            @Valid @RequestBody CreateUserProfileRequest request
    ) {
        Profile response = profileService.updateUserProfile(userId, profileId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{profileId}")
    public ResponseEntity<Void> deleteUserProfile(
            @RequestHeader(USER_ID_HEADER) UUID userId,
            @PathVariable UUID profileId
    ) {
        profileService.deleteUserProfile(userId, profileId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteAllUserProfiles(
            @RequestHeader(USER_ID_HEADER) UUID userId
    ) {
        profileService.deleteAllUserProfiles(userId);
        return ResponseEntity.noContent().build();
    }

}
