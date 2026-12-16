package com.raviranjan.os.repository;

import com.raviranjan.os.domain.entity.PortfolioPublication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PortfolioPublicationRepository extends JpaRepository<PortfolioPublication, UUID> {

    Optional<PortfolioPublication> findFirstByPortfolioIdOrderByVersionDesc(UUID portfolioId);

    Optional<PortfolioPublication> findByPortfolioIdAndVersion(UUID portfolioId, int version);
}
