package com.mariuszilinskas.streamix.users.profile.service;

import com.mariuszilinskas.streamix.users.profile.dto.UserProfileRequest;
import com.mariuszilinskas.streamix.users.profile.model.Profile;

import java.util.List;
import java.util.UUID;

/**
 * Defines the business operations for creating and managing user profiles.
 */
public interface ProfileService {

    Profile createUserProfile(UUID userId, UserProfileRequest request);

    List<Profile> getAllUserProfiles(UUID userId);

    Profile getUserProfile(UUID userId, UUID profileId);

    Profile updateUserProfile(UUID userId, UUID profileId, UserProfileRequest request);

    void deleteUserProfile(UUID userId, UUID profileId);

    void deleteAllUserProfiles(UUID userId);

}
