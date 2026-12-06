package com.mariuszilinskas.streamix.users.profile.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Defines low-level file operations against an S3-compatible object store.
 */
public interface S3Service {

    void uploadFile(String bucketName, String objectKey, MultipartFile file) throws IOException;

    void deleteFile(String objectKey, String bucketName);

}
