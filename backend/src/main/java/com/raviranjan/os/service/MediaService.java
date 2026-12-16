package com.raviranjan.os.service;

import com.raviranjan.os.dto.portfolio.MediaAssetDto;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface MediaService {

    MediaAssetDto upload(UUID ownerId, MultipartFile file, String kind);

    List<MediaAssetDto> list(UUID ownerId);

    void delete(UUID ownerId, UUID assetId);

    /** Bytes of a live asset, for the public read path. */
    MediaDownload download(UUID assetId);

    record MediaDownload(byte[] bytes, String contentType, String etag) {}
}
