package com.raviranjan.os.repository;

import com.raviranjan.os.domain.entity.UserTemplatePreference;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserTemplatePreferenceRepository extends JpaRepository<UserTemplatePreference, UUID> {

    Optional<UserTemplatePreference> findByUserId(UUID userId);
}
