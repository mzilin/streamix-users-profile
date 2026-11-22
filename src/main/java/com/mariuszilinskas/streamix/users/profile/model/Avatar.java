package com.mariuszilinskas.streamix.users.profile.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Represents a system-managed avatar image that can be assigned to a user profile.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "avatars", schema = "streamix_profile")
public class Avatar {

    @Id
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "avatar_name", nullable = false, unique = true)
    private String avatarName;

    @Column(name = "object_key", nullable = false)
    private String objectKey;

    @Column(name = "image_url", nullable = false)
    private String imageUrl;

    public Avatar(String avatarName, String objectKey, String imageUrl) {
        this.id = UUID.randomUUID();
        this.avatarName = avatarName;
        this.objectKey = objectKey;
        this.imageUrl = imageUrl;
    }

    public void updateAvatar(String avatarName, String objectKey, String imageUrl) {
        this.avatarName = avatarName;
        this.objectKey = objectKey;
        this.imageUrl = imageUrl;
    }

}
