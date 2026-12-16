package com.raviranjan.os.repository;

import com.raviranjan.os.domain.entity.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, UUID> {

    List<Subscription> findByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<Subscription> findFirstByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<Subscription> findFirstByUserIdAndStatusInOrderByCreatedAtDesc(
            UUID userId, List<com.raviranjan.os.domain.enums.SubscriptionStatus> statuses);

    List<Subscription> findByStatusIn(List<com.raviranjan.os.domain.enums.SubscriptionStatus> statuses);
}
