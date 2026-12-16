package com.raviranjan.os.repository;

import com.raviranjan.os.domain.entity.AiSuggestion;
import com.raviranjan.os.domain.enums.SuggestionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AiSuggestionRepository extends JpaRepository<AiSuggestion, UUID> {

    List<AiSuggestion> findByUserIdOrderByCreatedAtDesc(UUID userId);

    List<AiSuggestion> findByUserIdAndStatusOrderByCreatedAtDesc(UUID userId, SuggestionStatus status);

    Optional<AiSuggestion> findByIdAndUserId(UUID id, UUID userId);
}
