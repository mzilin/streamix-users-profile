package com.mariuszilinskas.streamix.users.profile.service;

import com.mariuszilinskas.streamix.users.profile.dto.CreateAvatarRequest;
import com.mariuszilinskas.streamix.users.profile.dto.UpdateAvatarRequest;
import com.mariuszilinskas.streamix.users.profile.exception.IncorrectFileException;
import com.mariuszilinskas.streamix.users.profile.model.Avatar;
import com.mariuszilinskas.streamix.users.profile.properties.AwsProperties;
import com.mariuszilinskas.streamix.users.profile.repository.AvatarRepository;
import com.mariuszilinskas.streamix.web.exception.EntityExistsException;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AvatarServiceImpl implements AvatarService {

    private final AvatarRepository avatarRepository;
    private final S3Service s3Service;
    private final AwsProperties awsProperties;

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            ".jpg", ".jpeg", ".png", ".gif", ".bmp", ".tiff", ".webp", ".svg"
    );

    @Override
    @Transactional
    public Avatar createAvatar(CreateAvatarRequest request) throws IOException {
        log.info("Creating Avatar: '{}", request.avatarName());
        checkNameExists(request.avatarName());

        String objectKey = generateObjectKey(request.file().getOriginalFilename());
        s3Service.uploadFile(awsProperties.s3().avatarBucketName(), objectKey, request.file());

        Avatar newAvatar = new Avatar(request.avatarName(), objectKey, generateObjectUrl(objectKey));
        return avatarRepository.save(newAvatar);
    }

    @Override
    @Transactional
    public Avatar updateAvatar(UUID avatarId, UpdateAvatarRequest request) throws IOException {
        log.info("Updating Avatar [id: '{}']", avatarId);

        Avatar avatar = findAvatarById(avatarId);
        checkNameExistsForUpdate(request.avatarName(), avatarId);

        if (request.file() != null && !request.file().isEmpty()) {
            String bucketName = awsProperties.s3().avatarBucketName();
            String previousObjectKey = avatar.getObjectKey();

            String objectKey = generateObjectKey(request.file().getOriginalFilename());
            s3Service.uploadFile(bucketName, objectKey, request.file());

            avatar.updateAvatar(request.avatarName(), objectKey, generateObjectUrl(objectKey));
            Avatar updatedAvatar = avatarRepository.save(avatar);
            s3Service.deleteFile(previousObjectKey, bucketName);

            return updatedAvatar;
        }

        avatar.updateAvatar(request.avatarName(), avatar.getObjectKey(), avatar.getImageUrl());
        return avatarRepository.save(avatar);
    }

    private void checkNameExistsForUpdate(String avatarName, UUID avatarId) {
        if (avatarRepository.existsByAvatarNameAndIdNot(avatarName, avatarId)) {
            throw new EntityExistsException(Avatar.class, "name", avatarName);
        }
    }

    private void checkNameExists(String avatarName) {
        if (avatarRepository.existsByAvatarName(avatarName)) {
            throw new EntityExistsException(Avatar.class, "name", avatarName);
        }
    }

    private String generateObjectKey(String originalFileName) {
        String fileExtension = getFileExtension(originalFileName);
        return UUID.randomUUID() + fileExtension;
    }

    private String getFileExtension(String originalFileName) {
        if (originalFileName == null || originalFileName.lastIndexOf(".") == -1)
            throw new IncorrectFileException("No extension found");

        String extension = originalFileName.substring(originalFileName.lastIndexOf(".")).toLowerCase();

        if (ALLOWED_EXTENSIONS.contains(extension))
            return extension;

        throw new IncorrectFileException(extension);
    }

    private String generateObjectUrl(String objectKey) {
        return String.format(
                "https://%s.s3.%s.amazonaws.com/%s",
                awsProperties.s3().avatarBucketName(),
                awsProperties.s3().region(),
                objectKey
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<Avatar> getAvatars() {
        log.info("Getting all Avatars");
        return avatarRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Avatar getAvatar(UUID avatarId) {
        log.info("Getting Avatar [id: '{}']", avatarId);
        return findAvatarById(avatarId);
    }

    @Override
    @Transactional(readOnly = true)
    public Avatar getRandomAvatar() {
        log.info("Getting random Avatar");
        List<Avatar> avatars = avatarRepository.findAll();
        if (avatars.isEmpty()) {
            return null;
        }
        Random random = new Random();
        return avatars.get(random.nextInt(avatars.size()));
    }

    @Override
    @Transactional
    public void deleteAvatar(UUID avatarId) {
        log.info("Deleting Avatar [id: '{}']", avatarId);
        Avatar avatar = findAvatarById(avatarId);
        s3Service.deleteFile(avatar.getObjectKey(), awsProperties.s3().avatarBucketName());
        avatarRepository.delete(avatar);
    }

    private Avatar findAvatarById(UUID avatarId) {
        return avatarRepository.findById(avatarId)
                .orElseThrow(() -> new ResourceNotFoundException(Avatar.class, "id", avatarId));
    }
}
