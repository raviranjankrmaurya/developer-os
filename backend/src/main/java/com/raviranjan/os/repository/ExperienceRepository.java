package com.raviranjan.os.repository;

import com.raviranjan.os.domain.entity.Experience;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ExperienceRepository extends JpaRepository<Experience, UUID> {
    List<Experience> findAllByOrderByStartDateDesc();

    List<Experience> findByUserIdOrderByStartDateDesc(UUID userId);

    List<Experience> findByUserIdIsNullOrderByStartDateDesc();

    Optional<Experience> findByIdAndUserId(UUID id, UUID userId);
}
