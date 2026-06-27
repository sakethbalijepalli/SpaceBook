package com.spacebook.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request to presign a direct-to-S3 photo upload.
 *
 * @param fileName    the original file name, used to derive the stored object's extension
 * @param contentType the MIME type of the upload, validated against an image allow-list
 */
public record PresignRequest(
        @NotBlank String fileName,
        @NotBlank String contentType
) {
}
