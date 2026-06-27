package com.spacebook.dto;

/**
 * Result of presigning a photo upload.
 *
 * @param uploadUrl         the presigned URL the client PUTs the file bytes to
 * @param publicUrl         the URL the uploaded object will be publicly served from
 * @param key               the S3 object key
 * @param expiresInSeconds  how long the presigned URL remains valid
 */
public record PresignResponse(
        String uploadUrl,
        String publicUrl,
        String key,
        long expiresInSeconds
) {
}
