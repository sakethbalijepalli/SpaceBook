package com.spacebook.controller;

import com.spacebook.dto.ApiResponse;
import com.spacebook.dto.PresignRequest;
import com.spacebook.dto.PresignResponse;
import com.spacebook.security.UserPrincipal;
import com.spacebook.service.UploadService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authenticated endpoint for obtaining presigned S3 upload URLs for listing photos.
 */
@RestController
@RequestMapping("/uploads")
public class UploadController {

    private final UploadService uploadService;

    /**
     * Creates the upload controller with the presigning service.
     */
    public UploadController(UploadService uploadService) {
        this.uploadService = uploadService;
    }

    /**
     * Presigns a direct-to-S3 upload for the authenticated user.
     *
     * @param request       the file name and content type to presign
     * @param userPrincipal the authenticated user principal
     * @return the presigned upload details, 401 if unauthenticated, 400 for an unsupported type,
     *         or 503 if uploads are not configured
     */
    @PostMapping("/presign")
    public ResponseEntity<ApiResponse<PresignResponse>> presign(
            @Valid @RequestBody PresignRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        if (userPrincipal == null) {
            return ResponseEntity.status(401).build();
        }
        try {
            PresignResponse response = uploadService.presignUpload(
                    userPrincipal.getId(), request.fileName(), request.contentType(), request.contentLength());
            return ResponseEntity.ok(ApiResponse.ok(response));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(ApiResponse.error("UPLOADS_NOT_CONFIGURED", ex.getMessage()));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("BAD_REQUEST", ex.getMessage()));
        }
    }
}
