package com.spacebook.service;

import com.spacebook.dto.PresignResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Issues presigned S3 PUT URLs for direct browser photo uploads. When S3 is not configured
 * (no presigner bean), presigning fails fast with a clear {@link IllegalStateException}.
 */
@Service
public class UploadService {

    /** Allowed image and video content types mapped to the extension used for the stored object. */
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "video/mp4", "mp4",
            "video/webm", "webm",
            "video/quicktime", "mov"
    );

    /** Per-file size caps, applied by media kind. */
    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;   // 5 MB
    private static final long MAX_VIDEO_BYTES = 50L * 1024 * 1024;  // 50 MB

    private final ObjectProvider<S3Presigner> presignerProvider;
    private final String bucket;
    private final String region;
    private final int presignTtlMinutes;

    /**
     * Creates the upload service with the (optional) presigner and S3 location configuration.
     */
    public UploadService(ObjectProvider<S3Presigner> presignerProvider,
                         @Value("${spacebook.aws.s3.bucket:}") String bucket,
                         @Value("${spacebook.aws.s3.region:}") String region,
                         @Value("${spacebook.aws.s3.presign-ttl-minutes:10}") int presignTtlMinutes) {
        this.presignerProvider = presignerProvider;
        this.bucket = bucket;
        this.region = region;
        this.presignTtlMinutes = presignTtlMinutes;
    }

    /**
     * Generates a presigned PUT URL for an image or video upload owned by the given user.
     *
     * @param userId        the uploading user's id, used to namespace the object key
     * @param fileName      the original file name (currently unused; the stored object's extension is
     *                      derived from {@code contentType} via the allow-list)
     * @param contentType   the media MIME type; must be an allowed image or video type
     * @param contentLength the declared upload size in bytes; must be within the per-kind cap
     * @return the presigned upload URL, the eventual public URL, the key, and the TTL
     * @throws IllegalStateException    if S3 uploads are not configured
     * @throws IllegalArgumentException if the content type is not allowed, or the size is invalid or
     *                                  exceeds the per-kind limit (5 MB image / 50 MB video)
     */
    public PresignResponse presignUpload(UUID userId, String fileName, String contentType, long contentLength) {
        S3Presigner presigner = presignerProvider.getIfAvailable();
        if (presigner == null) {
            throw new IllegalStateException("Uploads not configured");
        }

        String normalizedType = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT);
        String extension = ALLOWED_TYPES.get(normalizedType);
        if (extension == null) {
            throw new IllegalArgumentException("Unsupported media type: " + contentType);
        }

        boolean isVideo = normalizedType.startsWith("video/");
        long maxBytes = isVideo ? MAX_VIDEO_BYTES : MAX_IMAGE_BYTES;
        if (contentLength <= 0 || contentLength > maxBytes) {
            throw new IllegalArgumentException(
                    (isVideo ? "Video" : "Image") + " exceeds the " + (maxBytes / (1024 * 1024)) + " MB limit");
        }

        String key = "spaces/" + userId + "/" + UUID.randomUUID() + "." + extension;
        Duration ttl = Duration.ofMinutes(presignTtlMinutes);

        PutObjectRequest objectRequest = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(normalizedType)
                .contentLength(contentLength)
                .build();

        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(ttl)
                .putObjectRequest(objectRequest)
                .build();

        PresignedPutObjectRequest presigned = presigner.presignPutObject(presignRequest);

        String publicUrl = "https://" + bucket + ".s3." + region + ".amazonaws.com/" + key;

        return new PresignResponse(
                presigned.url().toString(),
                publicUrl,
                key,
                ttl.toSeconds()
        );
    }
}
