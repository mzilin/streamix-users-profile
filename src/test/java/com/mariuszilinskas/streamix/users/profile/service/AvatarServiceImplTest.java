package com.mariuszilinskas.streamix.users.profile.service;

import com.mariuszilinskas.streamix.users.profile.dto.CreateAvatarRequest;
import com.mariuszilinskas.streamix.users.profile.dto.UpdateAvatarRequest;
import com.mariuszilinskas.streamix.users.profile.exception.FileUploadException;
import com.mariuszilinskas.streamix.users.profile.exception.IncorrectFileException;
import com.mariuszilinskas.streamix.users.profile.model.Avatar;
import com.mariuszilinskas.streamix.users.profile.properties.AwsProperties;
import com.mariuszilinskas.streamix.users.profile.repository.AvatarRepository;
import com.mariuszilinskas.streamix.web.exception.EntityExistsException;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AvatarServiceImplTest {

    @Mock
    private AvatarRepository avatarRepository;

    @Mock
    private S3Service s3Service;

    @Mock
    private AwsProperties awsProperties;

    @InjectMocks
    private AvatarServiceImpl avatarService;

    private UUID avatarId;
    private Avatar avatar;
    private Avatar avatar2;
    private CreateAvatarRequest createRequest;
    private MultipartFile multipartFile;

    // ------------------------------------

    @BeforeEach
    void setUp() {
        lenient().when(awsProperties.s3()).thenReturn(new AwsProperties.S3("region-name", "bucket-name"));

        avatar = new Avatar("Default", "test-avatar-key-1", "http://example.com/test-avatar-key-1.jpg");
        avatarId = avatar.getId();

        avatar2 = new Avatar("Kids", "test-avatar-key-2", "http://example.com/test-avatar-key-2.jpg");

        multipartFile = new MockMultipartFile("file", "filename.jpg", "image/jpeg", "some content".getBytes());
        createRequest = new CreateAvatarRequest(avatar.getAvatarName(), multipartFile);
    }

    // ------------------------------------

    @Test
    void testCreateAvatar_Success() throws IOException {
        // Arrange
        ArgumentCaptor<Avatar> captor = ArgumentCaptor.forClass(Avatar.class);

        when(avatarRepository.existsByAvatarName(createRequest.avatarName())).thenReturn(false);
        doNothing().when(s3Service).uploadFile(anyString(), anyString(), eq(createRequest.file()));
        when(avatarRepository.save(captor.capture())).thenReturn(avatar);

        // Act
        Avatar response = avatarService.createAvatar(createRequest);

        // Assert
        assertNotNull(response);

        verify(avatarRepository, times(1)).existsByAvatarName(createRequest.avatarName());
        verify(s3Service, times(1)).uploadFile(anyString(), anyString(), eq(createRequest.file()));
        verify(avatarRepository, times(1)).save(captor.capture());

        Avatar savedAvatar = captor.getValue();
        assertEquals(createRequest.avatarName(), savedAvatar.getAvatarName());
        assertNotNull(savedAvatar.getObjectKey());
        assertNotNull(savedAvatar.getImageUrl());
    }

    @Test
    void testCreateAvatar_S3BucketError() throws IOException {
        // Arrange
        when(avatarRepository.existsByAvatarName(createRequest.avatarName())).thenReturn(false);
        doThrow(FileUploadException.class).when(s3Service).uploadFile(anyString(), anyString(), eq(createRequest.file()));

        // Act & Assert
        assertThrows(FileUploadException.class, () -> avatarService.createAvatar(createRequest));

        // Assert
        verify(avatarRepository, times(1)).existsByAvatarName(createRequest.avatarName());
        verify(s3Service, times(1)).uploadFile(anyString(), anyString(), eq(createRequest.file()));
        verify(avatarRepository, never()).save(any(Avatar.class));
    }

    @Test
    void testCreateAvatar_NameExists() throws IOException {
        // Arrange
        when(avatarRepository.existsByAvatarName(createRequest.avatarName())).thenReturn(true);

        // Act & Assert
        assertThrows(EntityExistsException.class, () -> avatarService.createAvatar(createRequest));

        verify(avatarRepository, times(1)).existsByAvatarName(createRequest.avatarName());
        verify(s3Service, never()).uploadFile(anyString(), anyString(), any(MultipartFile.class));
        verify(avatarRepository, never()).save(any(Avatar.class));
    }

    @Test
    void testCreateAvatar_IncorrectFile() throws IOException {
        // Arrange
        multipartFile = new MockMultipartFile("file", "filename.txt", "text/plain", "some content".getBytes());
        createRequest = new CreateAvatarRequest(avatar.getAvatarName(), multipartFile);

        when(avatarRepository.existsByAvatarName(createRequest.avatarName())).thenReturn(false);

        // Act & Assert
        assertThrows(IncorrectFileException.class, () -> avatarService.createAvatar(createRequest));

        verify(avatarRepository, times(1)).existsByAvatarName(createRequest.avatarName());
        verify(s3Service, never()).uploadFile(anyString(), anyString(), any(MultipartFile.class));
        verify(avatarRepository, never()).save(any(Avatar.class));
    }

    // ------------------------------------

    @Test
    void testUpdateAvatar_Success_WithNewFile() throws IOException {
        // Arrange
        ArgumentCaptor<Avatar> captor = ArgumentCaptor.forClass(Avatar.class);
        MultipartFile newFile = new MockMultipartFile("file", "new-avatar.jpg", "image/jpeg", "new content".getBytes());
        UpdateAvatarRequest updateRequest = new UpdateAvatarRequest("Updated Avatar", newFile);
        String previousObjectKey = avatar.getObjectKey();

        when(avatarRepository.findById(avatarId)).thenReturn(Optional.of(avatar));
        when(avatarRepository.existsByAvatarNameAndIdNot(updateRequest.avatarName(), avatarId)).thenReturn(false);
        doNothing().when(s3Service).uploadFile(anyString(), anyString(), eq(newFile));
        when(avatarRepository.save(captor.capture())).thenReturn(avatar);
        doNothing().when(s3Service).deleteFile(eq(previousObjectKey), anyString());

        // Act
        Avatar response = avatarService.updateAvatar(avatarId, updateRequest);

        // Assert
        assertNotNull(response);

        verify(avatarRepository, times(1)).findById(avatarId);
        verify(avatarRepository, times(1)).existsByAvatarNameAndIdNot(updateRequest.avatarName(), avatarId);
        verify(s3Service, times(1)).uploadFile(anyString(), anyString(), eq(newFile));
        verify(avatarRepository, times(1)).save(captor.capture());
        verify(s3Service, times(1)).deleteFile(eq(previousObjectKey), anyString());

        Avatar savedAvatar = captor.getValue();
        assertEquals(updateRequest.avatarName(), savedAvatar.getAvatarName());
    }

    @Test
    void testUpdateAvatar_Success_WithoutFile() throws IOException {
        // Arrange
        ArgumentCaptor<Avatar> captor = ArgumentCaptor.forClass(Avatar.class);
        UpdateAvatarRequest updateRequest = new UpdateAvatarRequest("Updated Avatar", null);

        when(avatarRepository.findById(avatarId)).thenReturn(Optional.of(avatar));
        when(avatarRepository.existsByAvatarNameAndIdNot(updateRequest.avatarName(), avatarId)).thenReturn(false);
        when(avatarRepository.save(captor.capture())).thenReturn(avatar);

        // Act
        Avatar response = avatarService.updateAvatar(avatarId, updateRequest);

        // Assert
        assertNotNull(response);

        verify(avatarRepository, times(1)).findById(avatarId);
        verify(avatarRepository, times(1)).existsByAvatarNameAndIdNot(updateRequest.avatarName(), avatarId);
        verify(s3Service, never()).uploadFile(anyString(), anyString(), any());
        verify(s3Service, never()).deleteFile(anyString(), anyString());
        verify(avatarRepository, times(1)).save(captor.capture());

        Avatar savedAvatar = captor.getValue();
        assertEquals(updateRequest.avatarName(), savedAvatar.getAvatarName());
    }

    @Test
    void testUpdateAvatar_NameExists() throws IOException {
        // Arrange
        UpdateAvatarRequest updateRequest = new UpdateAvatarRequest(avatar2.getAvatarName(), null);

        when(avatarRepository.findById(avatarId)).thenReturn(Optional.of(avatar));
        when(avatarRepository.existsByAvatarNameAndIdNot(updateRequest.avatarName(), avatarId)).thenReturn(true);

        // Act & Assert
        assertThrows(EntityExistsException.class, () -> avatarService.updateAvatar(avatarId, updateRequest));

        verify(avatarRepository, times(1)).findById(avatarId);
        verify(avatarRepository, times(1)).existsByAvatarNameAndIdNot(updateRequest.avatarName(), avatarId);
        verify(s3Service, never()).uploadFile(anyString(), anyString(), any());
        verify(s3Service, never()).deleteFile(anyString(), anyString());
        verify(avatarRepository, never()).save(any(Avatar.class));
    }

    @Test
    void testUpdateAvatar_S3UploadError() throws IOException {
        // Arrange
        MultipartFile newFile = new MockMultipartFile("file", "new-avatar.jpg", "image/jpeg", "new content".getBytes());
        UpdateAvatarRequest updateRequest = new UpdateAvatarRequest("Updated Avatar", newFile);

        when(avatarRepository.findById(avatarId)).thenReturn(Optional.of(avatar));
        when(avatarRepository.existsByAvatarNameAndIdNot(updateRequest.avatarName(), avatarId)).thenReturn(false);
        doThrow(FileUploadException.class).when(s3Service).uploadFile(anyString(), anyString(), eq(newFile));

        // Act & Assert
        assertThrows(FileUploadException.class, () -> avatarService.updateAvatar(avatarId, updateRequest));

        verify(avatarRepository, times(1)).findById(avatarId);
        verify(avatarRepository, times(1)).existsByAvatarNameAndIdNot(updateRequest.avatarName(), avatarId);
        verify(s3Service, times(1)).uploadFile(anyString(), anyString(), eq(newFile));
        verify(s3Service, never()).deleteFile(anyString(), anyString());
        verify(avatarRepository, never()).save(any(Avatar.class));
    }

    @Test
    void testUpdateAvatar_IncorrectFile() throws IOException {
        // Arrange
        MultipartFile badFile = new MockMultipartFile("file", "filename.txt", "text/plain", "some content".getBytes());
        UpdateAvatarRequest updateRequest = new UpdateAvatarRequest("Updated Avatar", badFile);

        when(avatarRepository.findById(avatarId)).thenReturn(Optional.of(avatar));
        when(avatarRepository.existsByAvatarNameAndIdNot(updateRequest.avatarName(), avatarId)).thenReturn(false);

        // Act & Assert
        assertThrows(IncorrectFileException.class, () -> avatarService.updateAvatar(avatarId, updateRequest));

        verify(avatarRepository, times(1)).findById(avatarId);
        verify(avatarRepository, times(1)).existsByAvatarNameAndIdNot(updateRequest.avatarName(), avatarId);
        verify(s3Service, never()).uploadFile(anyString(), anyString(), any());
        verify(s3Service, never()).deleteFile(anyString(), anyString());
        verify(avatarRepository, never()).save(any(Avatar.class));
    }

    @Test
    void testUpdateAvatar_NonExistentAvatar() throws IOException {
        // Arrange
        UUID nonExistentAvatarId = UUID.randomUUID();
        UpdateAvatarRequest updateRequest = new UpdateAvatarRequest("Updated Avatar", null);

        when(avatarRepository.findById(nonExistentAvatarId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> avatarService.updateAvatar(nonExistentAvatarId, updateRequest));

        verify(avatarRepository, times(1)).findById(nonExistentAvatarId);
        verify(avatarRepository, never()).existsByAvatarNameAndIdNot(anyString(), any(UUID.class));
        verify(s3Service, never()).uploadFile(anyString(), anyString(), any());
        verify(s3Service, never()).deleteFile(anyString(), anyString());
        verify(avatarRepository, never()).save(any(Avatar.class));
    }

    // ------------------------------------

    @Test
    void testGetAvatars_Success() {
        // Arrange
        List<Avatar> avatars = List.of(avatar, avatar2);
        when(avatarRepository.findAll()).thenReturn(avatars);

        // Act
        List<Avatar> response = avatarService.getAvatars();

        // Assert
        assertNotNull(response);
        assertEquals(2, response.size());
        assertEquals(avatar.getId(), response.get(0).getId());
        assertEquals(avatar.getAvatarName(), response.get(0).getAvatarName());
        assertEquals(avatar2.getId(), response.get(1).getId());
        assertEquals(avatar2.getAvatarName(), response.get(1).getAvatarName());

        verify(avatarRepository, times(1)).findAll();
    }

    // ------------------------------------

    @Test
    void testGetAvatar_Success() {
        // Arrange
        when(avatarRepository.findById(avatarId)).thenReturn(Optional.of(avatar));

        // Act
        Avatar response = avatarService.getAvatar(avatarId);

        // Assert
        assertNotNull(response);
        assertEquals(avatar.getId(), response.getId());
        assertEquals(avatar.getAvatarName(), response.getAvatarName());

        verify(avatarRepository, times(1)).findById(avatarId);
    }

    @Test
    void testGetAvatar_NonExistentAvatar() {
        // Arrange
        UUID nonExistentAvatarId = UUID.randomUUID();
        when(avatarRepository.findById(nonExistentAvatarId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> avatarService.getAvatar(nonExistentAvatarId));

        // Assert
        verify(avatarRepository, times(1)).findById(nonExistentAvatarId);
    }

    // ------------------------------------

    @Test
    void testGetRandomAvatar_Success() {
        // Arrange
        List<Avatar> avatars = List.of(avatar, avatar2);
        when(avatarRepository.findAll()).thenReturn(avatars);

        // Act
        Avatar response = avatarService.getRandomAvatar();

        // Assert
        assertNotNull(response);
        assertTrue(avatars.contains(response));
        verify(avatarRepository, times(1)).findAll();
    }

    @Test
    void testGetRandomAvatar_NoAvatarsFound_ReturnsNull() {
        // Arrange
        when(avatarRepository.findAll()).thenReturn(Collections.emptyList());

        // Act & Assert
        Avatar result = avatarService.getRandomAvatar();

        // Assert
        assertNull(result);
        verify(avatarRepository, times(1)).findAll();
    }

    // ------------------------------------

    @Test
    void testDeleteAvatar_Success() {
        // Arrange
        when(avatarRepository.findById(avatarId)).thenReturn(Optional.of(avatar));
        doNothing().when(s3Service).deleteFile(eq(avatar.getObjectKey()), anyString());
        doNothing().when(avatarRepository).delete(avatar);

        // Act
        avatarService.deleteAvatar(avatarId);

        // Assert
        verify(avatarRepository, times(1)).findById(avatarId);
        verify(s3Service, times(1)).deleteFile(eq(avatar.getObjectKey()), anyString());
        verify(avatarRepository, times(1)).delete(avatar);

        when(avatarRepository.findById(avatarId)).thenReturn(Optional.empty());
        assertFalse(avatarRepository.findById(avatarId).isPresent());
    }

    @Test
    void testDeleteAvatar_S3BucketError() {
        // Arrange
        when(avatarRepository.findById(avatarId)).thenReturn(Optional.of(avatar));
        doThrow(FileUploadException.class).when(s3Service).deleteFile(eq(avatar.getObjectKey()), anyString());

        // Act & Assert
        assertThrows(FileUploadException.class, () -> avatarService.deleteAvatar(avatarId));

        // Assert
        verify(avatarRepository, times(1)).findById(avatarId);
        verify(s3Service, times(1)).deleteFile(eq(avatar.getObjectKey()), anyString());
        verify(avatarRepository, never()).delete(avatar);

        when(avatarRepository.findById(avatarId)).thenReturn(Optional.of(avatar));
        assertTrue(avatarRepository.findById(avatarId).isPresent());
    }

    @Test
    void testDeleteAvatar_NonExistingAvatar() {
        // Arrange
        UUID nonExistentAvatarId = UUID.randomUUID();
        when(avatarRepository.findById(nonExistentAvatarId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> avatarService.deleteAvatar(nonExistentAvatarId));

        // Assert
        verify(avatarRepository, times(1)).findById(nonExistentAvatarId);
        verify(s3Service, never()).deleteFile(anyString(), anyString());
        verify(avatarRepository, never()).delete(any(Avatar.class));
    }

}
