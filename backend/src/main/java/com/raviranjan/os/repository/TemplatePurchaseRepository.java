package com.raviranjan.os.repository;

import com.raviranjan.os.domain.entity.TemplatePurchase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TemplatePurchaseRepository extends JpaRepository<TemplatePurchase, UUID> {

    List<TemplatePurchase> findByUserId(UUID userId);

    Optional<TemplatePurchase> findByUserIdAndTemplateId(UUID userId, UUID templateId);
}
