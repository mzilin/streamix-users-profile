package com.mariuszilinskas.streamix.users.profile.service;

import com.mariuszilinskas.streamix.users.profile.dto.UserProfileRequest;
import com.mariuszilinskas.streamix.users.profile.model.Avatar;
import com.mariuszilinskas.streamix.users.profile.model.Profile;
import com.mariuszilinskas.streamix.users.profile.repository.ProfileRepository;
import com.mariuszilinskas.streamix.web.exception.EntityExistsException;
import com.mariuszilinskas.streamix.web.exception.EntityLimitExceededException;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProfileServiceImplTest {

    @Mock
    private ProfileRepository profileRepository;

    @Mock
    private AvatarService avatarService;

    @InjectMocks
    private ProfileServiceImpl profileService;

    // ------------------------------------

    private final UUID userId = UUID.randomUUID();
    private final Avatar avatar = new Avatar("Avatar 1", "avatars/avatar-1.png", "https://example.com/avatar-1.png");
    private final UUID avatarId = avatar.getId();
    private Profile profile;
    private Profile profile2;
    private UUID profileId;
    private UserProfileRequest request;

    // ------------------------------------

    @BeforeEach
    void setUp() {
        profile = new Profile(userId);
        profile.updateProfile("Profile 1", avatar, false);
        profileId = profile.getId();

        profile2 = new Profile(userId);
        profile2.updateProfile("Profile 2", avatar, true);

        request = new UserProfileRequest(
                profile.getProfileName(),
                avatarId,
                profile.isKid()
        );
    }

    // ------------------------------------

    @Test
    void testCreateUserProfile_Success() {
        // Arrange
        ArgumentCaptor<Profile> captor = ArgumentCaptor.forClass(Profile.class);

        when(profileRepository.findAllByUserId(userId)).thenReturn(Collections.emptyList());
        when(profileRepository.existsByUserIdAndProfileName(userId, request.profileName())).thenReturn(false);
        when(avatarService.getAvatar(request.avatarId())).thenReturn(avatar);
        when(profileRepository.save(captor.capture())).thenReturn(profile);

        // Act
        Profile response = profileService.createUserProfile(userId, request);

        // Assert
        assertNotNull(response);

        verify(profileRepository, times(1)).findAllByUserId(userId);
        verify(profileRepository, times(1)).existsByUserIdAndProfileName(userId, request.profileName());
        verify(avatarService, times(1)).getAvatar(avatarId);
        verify(profileRepository, times(1)).save(captor.capture());

        Profile savedProfile = captor.getValue();
        assertEquals(request.profileName(), savedProfile.getProfileName());
        assertEquals(request.avatarId(), savedProfile.getAvatar().getId());
        assertEquals(request.isKid(), savedProfile.isKid());
    }

    @Test
    void testCreateUserProfile_NameExists() {
        // Arrange
        when(profileRepository.findAllByUserId(userId)).thenReturn(List.of(new Profile(userId)));
        when(profileRepository.existsByUserIdAndProfileName(userId, request.profileName())).thenReturn(true);

        // Act & Assert
        assertThrows(EntityExistsException.class, () -> profileService.createUserProfile(userId, request));

        verify(profileRepository, times(1)).findAllByUserId(userId);
        verify(profileRepository, times(1)).existsByUserIdAndProfileName(any(UUID.class), anyString());
        verify(avatarService, never()).getAvatar(any(UUID.class));
        verify(profileRepository, never()).save(any(Profile.class));
    }

    @Test
    void testCreateUserProfile_MaxProfilesPerUser() {
        // Arrange
        when(profileRepository.findAllByUserId(userId)).thenReturn(Collections.nCopies(6, new Profile(userId)));

        // Act & Assert
        assertThrows(EntityLimitExceededException.class, () -> profileService.createUserProfile(userId, request));

        verify(profileRepository, times(1)).findAllByUserId(userId);
        verify(profileRepository, never()).existsByUserIdAndProfileName(any(UUID.class), anyString());
        verify(avatarService, never()).getAvatar(any(UUID.class));
        verify(profileRepository, never()).save(any(Profile.class));
    }

    // ------------------------------------

    @Test
    void testGetAllUserProfiles_Success() {
        // Arrange
        List<Profile> profiles = List.of(profile, profile2);
        when(profileRepository.findAllByUserId(userId)).thenReturn(profiles);

        // Act
        List<Profile> response = profileService.getAllUserProfiles(userId);

        // Assert
        assertNotNull(response);
        assertEquals(2, response.size());
        assertEquals(profile.getId(), response.get(0).getId());
        assertEquals(profile.getProfileName(), response.get(0).getProfileName());
        assertEquals(profile2.getId(), response.get(1).getId());
        assertEquals(profile2.getProfileName(), response.get(1).getProfileName());

        verify(profileRepository, times(1)).findAllByUserId(userId);
    }

    // ------------------------------------

    @Test
    void testGetUserProfile_Success() {
        // Arrange
        when(profileRepository.findByIdAndUserId(avatarId, userId)).thenReturn(Optional.of(profile));

        // Act
        Profile response = profileService.getUserProfile(userId, avatarId);

        // Assert
        assertNotNull(response);
        assertEquals(profile.getId(), response.getId());
        assertEquals(profile.getProfileName(), response.getProfileName());

        verify(profileRepository, times(1)).findByIdAndUserId(avatarId, userId);
    }

    @Test
    void testGetUserProfile_NonExistentUserProfile() {
        // Arrange
        UUID nonExistentProfileId = UUID.randomUUID();
        when(profileRepository.findByIdAndUserId(nonExistentProfileId, userId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> profileService.getUserProfile(userId, nonExistentProfileId));

        verify(profileRepository, times(1)).findByIdAndUserId(nonExistentProfileId, userId);
    }

    // ------------------------------------

    @Test
    void testUpdateUserProfile_Success() {
        // Arrange
        ArgumentCaptor<Profile> captor = ArgumentCaptor.forClass(Profile.class);
        UserProfileRequest updateRequest = new UserProfileRequest("Updated Profile", avatarId, true);

        when(profileRepository.findByIdAndUserId(profileId, userId)).thenReturn(Optional.of(profile));
        when(profileRepository.existsByUserIdAndProfileNameAndIdNot(userId, updateRequest.profileName(), profileId)).thenReturn(false);
        when(avatarService.getAvatar(updateRequest.avatarId())).thenReturn(avatar);
        when(profileRepository.save(captor.capture())).thenReturn(profile);

        // Act
        Profile response = profileService.updateUserProfile(userId, profileId, updateRequest);

        // Assert
        assertNotNull(response);

        verify(profileRepository, times(1)).findByIdAndUserId(profileId, userId);
        verify(profileRepository, times(1)).existsByUserIdAndProfileNameAndIdNot(userId, updateRequest.profileName(), profileId);
        verify(avatarService, times(1)).getAvatar(avatarId);
        verify(profileRepository, times(1)).save(captor.capture());

        Profile savedProfile = captor.getValue();
        assertEquals(updateRequest.profileName(), savedProfile.getProfileName());
        assertEquals(updateRequest.avatarId(), savedProfile.getAvatar().getId());
        assertEquals(updateRequest.isKid(), savedProfile.isKid());
    }

    @Test
    void testUpdateUserProfile_SameName_Success() {
        // Arrange
        when(profileRepository.findByIdAndUserId(profileId, userId)).thenReturn(Optional.of(profile));
        when(profileRepository.existsByUserIdAndProfileNameAndIdNot(userId, request.profileName(), profileId)).thenReturn(false);
        when(avatarService.getAvatar(request.avatarId())).thenReturn(avatar);
        when(profileRepository.save(any(Profile.class))).thenReturn(profile);

        // Act
        Profile response = profileService.updateUserProfile(userId, profileId, request);

        // Assert
        assertNotNull(response);
        verify(profileRepository, times(1)).existsByUserIdAndProfileNameAndIdNot(userId, request.profileName(), profileId);
        verify(profileRepository, times(1)).save(any(Profile.class));
    }

    @Test
    void testUpdateUserProfile_NameExists() {
        // Arrange
        UserProfileRequest updateRequest = new UserProfileRequest(profile2.getProfileName(), avatarId, false);

        when(profileRepository.findByIdAndUserId(profileId, userId)).thenReturn(Optional.of(profile));
        when(profileRepository.existsByUserIdAndProfileNameAndIdNot(userId, updateRequest.profileName(), profileId)).thenReturn(true);

        // Act & Assert
        assertThrows(EntityExistsException.class, () -> profileService.updateUserProfile(userId, profileId, updateRequest));

        verify(profileRepository, times(1)).findByIdAndUserId(profileId, userId);
        verify(profileRepository, times(1)).existsByUserIdAndProfileNameAndIdNot(userId, updateRequest.profileName(), profileId);
        verify(avatarService, never()).getAvatar(any(UUID.class));
        verify(profileRepository, never()).save(any(Profile.class));
    }

    @Test
    void testUpdateUserProfile_NonExistentProfile() {
        // Arrange
        UUID nonExistentProfileId = UUID.randomUUID();
        when(profileRepository.findByIdAndUserId(nonExistentProfileId, userId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> profileService.updateUserProfile(userId, nonExistentProfileId, request));

        verify(profileRepository, times(1)).findByIdAndUserId(nonExistentProfileId, userId);
        verify(profileRepository, never()).existsByUserIdAndProfileNameAndIdNot(any(UUID.class), anyString(), any(UUID.class));
        verify(avatarService, never()).getAvatar(any(UUID.class));
        verify(profileRepository, never()).save(any(Profile.class));
    }

    // ------------------------------------

    @Test
    void testDeleteUserProfile_Success() {
        // Arrange
        when(profileRepository.findByIdAndUserId(profileId, userId)).thenReturn(Optional.of(profile));
        doNothing().when(profileRepository).delete(profile);

        // Act
        profileService.deleteUserProfile(userId, profileId);

        // Assert
        verify(profileRepository, times(1)).findByIdAndUserId(profileId, userId);
        verify(profileRepository, times(1)).delete(profile);

        when(profileRepository.findByIdAndUserId(profileId, userId)).thenReturn(Optional.empty());
        assertFalse(profileRepository.findByIdAndUserId(profileId, userId).isPresent());
    }

    @Test
    void testDeleteUserProfile_NonExistingProfile() {
        // Arrange
        UUID nonExistentAvatarId = UUID.randomUUID();
        when(profileRepository.findByIdAndUserId(nonExistentAvatarId, userId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> profileService.deleteUserProfile(userId, nonExistentAvatarId));

        // Assert
        verify(profileRepository, times(1)).findByIdAndUserId(nonExistentAvatarId, userId);
        verify(profileRepository, never()).delete(any(Profile.class));
    }

    // ------------------------------------

    @Test
    void testDeleteAllUserProfiles_Success() {
        // Arrange
        doNothing().when(profileRepository).deleteAllByUserId(userId);

        // Act
        profileService.deleteAllUserProfiles(userId);

        // Assert
        verify(profileRepository, times(1)).deleteAllByUserId(userId);
    }

}
