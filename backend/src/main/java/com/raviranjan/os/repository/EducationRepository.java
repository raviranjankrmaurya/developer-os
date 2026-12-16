package com.raviranjan.os.repository;

import com.raviranjan.os.domain.entity.Education;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EducationRepository extends JpaRepository<Education, UUID> {
    List<Education> findAllByOrderByStartDateDesc();

    List<Education> findByUserIdOrderByDisplayOrderAsc(UUID userId);

    List<Education> findByUserIdIsNullOrderByStartDateDesc();

    Optional<Education> findByIdAndUserId(UUID id, UUID userId);
}
