package com.mariuszilinskas.streamix.users.profile.controller.admin;

import com.mariuszilinskas.streamix.users.profile.dto.CreateAvatarRequest;
import com.mariuszilinskas.streamix.users.profile.dto.UpdateAvatarRequest;
import com.mariuszilinskas.streamix.users.profile.model.Avatar;
import com.mariuszilinskas.streamix.users.profile.service.AvatarService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

/**
 * REST controller for administrator-only avatar management operations.
 */
@RestController
@RequestMapping("/admin/avatars")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AvatarAdminController {

    private final AvatarService avatarService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Avatar> createAvatar(
            @RequestPart("avatarName") String avatarName,
            @RequestPart("file") MultipartFile file
    ) throws IOException {
        CreateAvatarRequest request = new CreateAvatarRequest(avatarName, file);
        Avatar response = avatarService.createAvatar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping(
            value = "/{avatarId}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<Avatar> updateAvatar(
            @PathVariable UUID avatarId,
            @RequestPart("avatarName") String avatarName,
            @RequestPart(value = "file", required = false) MultipartFile file
    ) throws IOException {
        UpdateAvatarRequest request = new UpdateAvatarRequest(avatarName, file);
        Avatar response = avatarService.updateAvatar(avatarId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{avatarId}")
    public ResponseEntity<Void> deleteAvatar(@PathVariable UUID avatarId) {
        avatarService.deleteAvatar(avatarId);
        return ResponseEntity.noContent().build();
    }

}
