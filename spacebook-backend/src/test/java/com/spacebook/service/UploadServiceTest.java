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
    private static final long ONE_KB = 1024L;
    private static final long MB = 1024L * 1024;

    private UploadService service() {
        return new UploadService(presignerProvider, "my-bucket", "ap-south-1", 10);
    }

    private PresignedPutObjectRequest stubPresigner() throws Exception {
        PresignedPutObjectRequest presigned = mock(PresignedPutObjectRequest.class);
        when(presigned.url()).thenReturn(URI.create("https://my-bucket.s3.amazonaws.com/upload").toURL());
        when(presigner.presignPutObject(any(PutObjectPresignRequest.class))).thenReturn(presigned);
        return presigned;
    }

    @Test
    void presign_whenNotConfigured_throwsIllegalState() {
        when(presignerProvider.getIfAvailable()).thenReturn(null);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> service().presignUpload(USER_ID, "a.jpg", "image/jpeg", ONE_KB));
        assertEquals("Uploads not configured", ex.getMessage());
    }

    @Test
    void presign_rejectsUnsupportedContentType() {
        when(presignerProvider.getIfAvailable()).thenReturn(presigner);

        assertThrows(IllegalArgumentException.class,
                () -> service().presignUpload(USER_ID, "doc.pdf", "application/pdf", ONE_KB));
        verify(presigner, never()).presignPutObject(any(PutObjectPresignRequest.class));
    }

    @Test
    void presign_rejectsOversizedImage() {
        when(presignerProvider.getIfAvailable()).thenReturn(presigner);

        assertThrows(IllegalArgumentException.class,
                () -> service().presignUpload(USER_ID, "big.jpg", "image/jpeg", 6 * MB));
        verify(presigner, never()).presignPutObject(any(PutObjectPresignRequest.class));
    }

    @Test
    void presign_rejectsOversizedVideo() {
        when(presignerProvider.getIfAvailable()).thenReturn(presigner);

        assertThrows(IllegalArgumentException.class,
                () -> service().presignUpload(USER_ID, "big.mp4", "video/mp4", 51 * MB));
        verify(presigner, never()).presignPutObject(any(PutObjectPresignRequest.class));
    }

    @Test
    void presign_allowsVideoUpToFiftyMb() throws Exception {
        when(presignerProvider.getIfAvailable()).thenReturn(presigner);
        stubPresigner();

        ArgumentCaptor<PutObjectPresignRequest> captor = ArgumentCaptor.forClass(PutObjectPresignRequest.class);

        PresignResponse res = service().presignUpload(USER_ID, "clip.MOV", "video/quicktime", 50 * MB);

        verify(presigner).presignPutObject(captor.capture());
        String key = captor.getValue().putObjectRequest().key();
        assertTrue(key.endsWith(".mov"), "key should use the mov extension for video/quicktime");
        assertEquals(key, res.key());
    }

    @Test
    void presign_buildsImageKeyPublicUrlAndBindsContentLength() throws Exception {
        when(presignerProvider.getIfAvailable()).thenReturn(presigner);
        stubPresigner();

        ArgumentCaptor<PutObjectPresignRequest> captor = ArgumentCaptor.forClass(PutObjectPresignRequest.class);

        PresignResponse res = service().presignUpload(USER_ID, "photo.PNG", "image/png", 2 * MB);

        verify(presigner).presignPutObject(captor.capture());
        var objectRequest = captor.getValue().putObjectRequest();
        String key = objectRequest.key();
        assertTrue(key.startsWith("spaces/" + USER_ID + "/"), "key should be namespaced by user id");
        assertTrue(key.endsWith(".png"), "key should use the png extension for image/png");
        assertEquals(2 * MB, objectRequest.contentLength(), "presigned request should bind the declared size");

        assertEquals(key, res.key());
        assertEquals("https://my-bucket.s3.ap-south-1.amazonaws.com/" + key, res.publicUrl());
        assertEquals(600, res.expiresInSeconds());
    }
}
