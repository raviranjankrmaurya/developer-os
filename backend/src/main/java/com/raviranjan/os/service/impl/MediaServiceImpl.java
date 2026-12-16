package com.raviranjan.os.service.impl;

import com.raviranjan.os.domain.entity.MediaAsset;
import com.raviranjan.os.dto.portfolio.MediaAssetDto;
import com.raviranjan.os.exception.BadRequestException;
import com.raviranjan.os.exception.ResourceNotFoundException;
import com.raviranjan.os.repository.MediaAssetRepository;
import com.raviranjan.os.service.MediaService;
import com.raviranjan.os.service.MediaStorage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class MediaServiceImpl implements MediaService {

    private static final long MAX_BYTES = 5L * 1024L * 1024L;
    private static final Set<String> ALLOWED_KINDS =
            Set.of("AVATAR", "PROJECT_IMAGE", "CERTIFICATE", "RESUME");

    private final MediaAssetRepository repository;
    private final MediaStorage storage;

    public MediaServiceImpl(MediaAssetRepository repository, MediaStorage storage) {
        this.repository = repository;
        this.storage = storage;
    }

    @Override
    @Transactional
    public MediaAssetDto upload(UUID ownerId, MultipartFile file, String kind) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Choose a file to upload");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BadRequestException("Files must be 5 MB or smaller");
        }
        String requestedKind = kind == null || kind.isBlank() ? "AVATAR" : kind.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_KINDS.contains(requestedKind)) {
            throw new BadRequestException("Unknown media kind: " + kind);
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("Could not read the uploaded file");
        }

        // The declared content type is a client claim; the bytes decide.
        String mime = detectImageType(bytes);
        if (mime == null) {
            throw new BadRequestException("Only PNG, JPEG and WebP images are accepted");
        }
        BufferedImage image = readImage(bytes);
        if (image == null) {
            throw new BadRequestException("That file is not a readable image");
        }

        String extension = mime.equals("image/png") ? "png" : mime.equals("image/webp") ? "webp" : "jpg";
        String key = ownerId + "/" + UUID.randomUUID() + "." + extension;
        storage.store(key, bytes, mime);

        MediaAsset asset = new MediaAsset();
        asset.setUserId(ownerId);
        asset.setKind(requestedKind);
        asset.setStorageKey(key);
        asset.setOriginalName(safeName(file.getOriginalFilename()));
        asset.setMimeType(mime);
        asset.setBytes(bytes.length);
        asset.setWidth(image.getWidth());
        asset.setHeight(image.getHeight());
        return new MediaAssetDto(repository.save(asset));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MediaAssetDto> list(UUID ownerId) {
        return repository.findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(ownerId).stream()
                .map(MediaAssetDto::new)
                .toList();
    }

    @Override
    @Transactional
    public void delete(UUID ownerId, UUID assetId) {
        MediaAsset asset = repository.findByIdAndUserIdAndDeletedAtIsNull(assetId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Media", "id", assetId));
        asset.setDeletedAt(Instant.now());
        repository.save(asset);
        // The row is kept for the audit trail; the bytes go immediately.
        storage.delete(asset.getStorageKey());
    }

    @Override
    @Transactional(readOnly = true)
    public MediaDownload download(UUID assetId) {
        MediaAsset asset = repository.findByIdAndDeletedAtIsNull(assetId)
                .orElseThrow(() -> new ResourceNotFoundException("Media", "id", assetId));
        return new MediaDownload(storage.read(asset.getStorageKey()), asset.getMimeType(), asset.getId().toString());
    }

    /** Returns the real image type from the magic bytes, or null when it is not an accepted image. */
    private String detectImageType(byte[] bytes) {
        if (bytes.length < 12) {
            return null;
        }
        if ((bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47) {
            return "image/png";
        }
        if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "image/webp";
        }
        return null;
    }

    private BufferedImage readImage(byte[] bytes) {
        try {
            return ImageIO.read(new ByteArrayInputStream(bytes));
        } catch (IOException e) {
            return null;
        }
    }

    private String safeName(String name) {
        if (name == null) {
            return null;
        }
        String cleaned = name.replaceAll("[\\\\/]", "_").trim();
        return cleaned.length() > 200 ? cleaned.substring(0, 200) : cleaned;
    }
}
