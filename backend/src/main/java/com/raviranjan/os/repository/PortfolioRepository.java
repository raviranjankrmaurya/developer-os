package com.raviranjan.os.repository;

import com.raviranjan.os.domain.entity.Portfolio;
import com.raviranjan.os.domain.enums.PortfolioStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PortfolioRepository extends JpaRepository<Portfolio, UUID> {

    Optional<Portfolio> findByUserId(UUID userId);

    List<Portfolio> findByStatus(PortfolioStatus status);
}
