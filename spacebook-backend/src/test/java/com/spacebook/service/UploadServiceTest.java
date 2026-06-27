package com.spacebook.service;

import com.spacebook.dto.PresignResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.net.URI;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UploadServiceTest {

    @Mock
    private ObjectProvider<S3Presigner> presignerProvider;

    @Mock
    private S3Presigner presigner;

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-0000000000aa");

    private UploadService service() {
        return new UploadService(presignerProvider, "my-bucket", "ap-south-1", 10);
    }

    @Test
    void presign_whenNotConfigured_throwsIllegalState() {
        when(presignerProvider.getIfAvailable()).thenReturn(null);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> service().presignUpload(USER_ID, "a.jpg", "image/jpeg"));
        assertEquals("Uploads not configured", ex.getMessage());
    }

    @Test
    void presign_rejectsNonImageContentType() {
        when(presignerProvider.getIfAvailable()).thenReturn(presigner);

        assertThrows(IllegalArgumentException.class,
                () -> service().presignUpload(USER_ID, "doc.pdf", "application/pdf"));
        verify(presigner, never()).presignPutObject(any(PutObjectPresignRequest.class));
    }

    @Test
    void presign_buildsImageKeyAndPublicUrl() throws Exception {
        when(presignerProvider.getIfAvailable()).thenReturn(presigner);

        PresignedPutObjectRequest presigned = mock(PresignedPutObjectRequest.class);
        when(presigned.url()).thenReturn(URI.create("https://my-bucket.s3.amazonaws.com/upload").toURL());
        when(presigner.presignPutObject(any(PutObjectPresignRequest.class))).thenReturn(presigned);

        ArgumentCaptor<PutObjectPresignRequest> captor = ArgumentCaptor.forClass(PutObjectPresignRequest.class);

        PresignResponse res = service().presignUpload(USER_ID, "photo.PNG", "image/png");

        verify(presigner).presignPutObject(captor.capture());
        String key = captor.getValue().putObjectRequest().key();
        assertTrue(key.startsWith("spaces/" + USER_ID + "/"), "key should be namespaced by user id");
        assertTrue(key.endsWith(".png"), "key should use the png extension for image/png");

        assertEquals(key, res.key());
        assertEquals("https://my-bucket.s3.ap-south-1.amazonaws.com/" + key, res.publicUrl());
        assertEquals(600, res.expiresInSeconds());
    }
}
