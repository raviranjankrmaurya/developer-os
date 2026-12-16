package com.raviranjan.os.repository;

import com.raviranjan.os.domain.entity.AiUsageEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface AiUsageEventRepository extends JpaRepository<AiUsageEvent, UUID> {

    List<AiUsageEvent> findByUserIdAndCreatedAtAfter(UUID userId, Instant since);

    @Query("select coalesce(sum(e.costMicros), 0) from AiUsageEvent e where e.userId = :userId")
    long totalCostMicros(UUID userId);
}
