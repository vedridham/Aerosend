package com.ridham.aerosend.repository;

import com.ridham.aerosend.domain.Transfer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface TransferRepository extends JpaRepository<Transfer, UUID> {

    Optional<Transfer> findByCode(String code);

    long deleteByExpiresAtBefore(Instant now);
    boolean existsByCode(String code);
}