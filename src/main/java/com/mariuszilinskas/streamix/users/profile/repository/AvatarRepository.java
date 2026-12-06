package com.mariuszilinskas.streamix.users.profile.repository;

import com.mariuszilinskas.streamix.users.profile.model.Avatar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AvatarRepository extends JpaRepository<Avatar, UUID> {

    boolean existsByAvatarName(String avatarName);

    boolean existsByAvatarNameAndIdNot(String avatarName, UUID id);

}
