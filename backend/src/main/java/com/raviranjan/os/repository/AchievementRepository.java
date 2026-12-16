package com.raviranjan.os.repository;

import com.raviranjan.os.domain.entity.Achievement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AchievementRepository extends JpaRepository<Achievement, UUID> {
    List<Achievement> findAllByOrderByDateDesc();

    List<Achievement> findByUserIdOrderByDisplayOrderAsc(UUID userId);

    List<Achievement> findByUserIdIsNullOrderByDateDesc();

    Optional<Achievement> findByIdAndUserId(UUID id, UUID userId);
    List<Achievement> findByFeaturedTrueOrderByDateDesc();
}
