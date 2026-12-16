package com.raviranjan.os.repository;

import com.raviranjan.os.domain.entity.PortfolioTemplate;
import com.raviranjan.os.domain.enums.TemplateStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PortfolioTemplateRepository extends JpaRepository<PortfolioTemplate, UUID> {

    Optional<PortfolioTemplate> findBySlug(String slug);

    List<PortfolioTemplate> findByStatusOrderBySortOrderAsc(TemplateStatus status);
}
