package com.mariuszilinskas.streamix.users.profile.service;

import com.mariuszilinskas.streamix.users.profile.dto.CreateAvatarRequest;
import com.mariuszilinskas.streamix.users.profile.dto.UpdateAvatarRequest;
import com.mariuszilinskas.streamix.users.profile.model.Avatar;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * Defines the business operations for managing system avatars.
 */
public interface AvatarService {

    Avatar createAvatar(CreateAvatarRequest request) throws IOException;

    Avatar updateAvatar(UUID avatarId, UpdateAvatarRequest request) throws IOException;

    List<Avatar> getAvatars();

    Avatar getAvatar(UUID avatarId);

    /**
     * Returns a random avatar, or null if no avatars exist.
     */
    Avatar getRandomAvatar();

    void deleteAvatar(UUID avatarId);

}
