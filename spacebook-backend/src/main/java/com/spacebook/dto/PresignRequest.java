package com.spacebook.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/**
 * Request to presign a direct-to-S3 media upload.
 *
 * @param fileName      the original file name, used to derive the stored object's extension
 * @param contentType   the MIME type of the upload, validated against an image/video allow-list
 * @param contentLength the upload size in bytes, validated against the per-kind size cap
 */
public record PresignRequest(
        @NotBlank String fileName,
        @NotBlank String contentType,
        @Positive long contentLength
) {
}
