package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.dto.portfolio.MediaAssetDto;
import com.raviranjan.os.security.OwnershipGuard;
import com.raviranjan.os.service.MediaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@RestController
@Tag(name = "Media", description = "Profile photos, project images and certificates")
public class MediaController {

    private final MediaService mediaService;
    private final OwnershipGuard ownershipGuard;

    public MediaController(MediaService mediaService, OwnershipGuard ownershipGuard) {
        this.mediaService = mediaService;
        this.ownershipGuard = ownershipGuard;
    }

    @PostMapping(value = "/api/v1/me/media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload an image")
    public ResponseEntity<ApiResponse<MediaAssetDto>> upload(
            @RequestPart("file") MultipartFile file,
            @RequestParam(name = "kind", required = false) String kind) {
        MediaAssetDto asset = mediaService.upload(ownershipGuard.requireUserId(), file, kind);
        return ResponseEntity.ok(ApiResponse.success("Uploaded.", asset));
    }

    @GetMapping("/api/v1/me/media")
    @Operation(summary = "My uploads")
    public ResponseEntity<ApiResponse<List<MediaAssetDto>>> list() {
        return ResponseEntity.ok(ApiResponse.success(mediaService.list(ownershipGuard.requireUserId())));
    }

    @DeleteMapping("/api/v1/me/media/{id}")
    @Operation(summary = "Delete an upload")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        mediaService.delete(ownershipGuard.requireUserId(), id);
        return ResponseEntity.ok(ApiResponse.success("Deleted.", null));
    }

    /**
     * Public read path for uploaded images. The id is an unguessable UUID, which is what makes a
     * plain URL acceptable here; nothing else about the upload is exposed.
     */
    @GetMapping("/api/public/media/{id}")
    @Operation(summary = "Fetch an uploaded image")
    public ResponseEntity<byte[]> download(@PathVariable UUID id) {
        MediaService.MediaDownload media = mediaService.download(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(media.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .eTag(media.etag())
                .body(media.bytes());
    }
}
