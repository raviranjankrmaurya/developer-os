package com.raviranjan.os.repository;

import com.raviranjan.os.domain.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    Optional<Transaction> findByProviderRef(String providerRef);

    List<Transaction> findByUserIdOrderByCreatedAtDesc(UUID userId);
}
