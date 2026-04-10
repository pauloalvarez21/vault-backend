package com.gaelectronica.vault.repository;

import com.gaelectronica.vault.model.TransferLimit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TransferLimitRepository extends JpaRepository<TransferLimit, Long> {
    Optional<TransferLimit> findByUserId(Long userId);
}
