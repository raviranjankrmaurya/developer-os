package com.raviranjan.os.repository;

import com.raviranjan.os.domain.entity.Entitlement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EntitlementRepository extends JpaRepository<Entitlement, UUID> {

    List<Entitlement> findByUserId(UUID userId);

    Optional<Entitlement> findByUserIdAndTemplateIdAndSource(
            UUID userId, UUID templateId, com.raviranjan.os.domain.enums.EntitlementSource source);
}
