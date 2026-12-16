package com.raviranjan.os.repository;

import com.raviranjan.os.domain.entity.MediaAsset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MediaAssetRepository extends JpaRepository<MediaAsset, UUID> {

    List<MediaAsset> findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID userId);

    Optional<MediaAsset> findByIdAndUserIdAndDeletedAtIsNull(UUID id, UUID userId);

    Optional<MediaAsset> findByIdAndDeletedAtIsNull(UUID id);
}
