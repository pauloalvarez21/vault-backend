package com.gaelectronica.vault.repository;

import com.gaelectronica.vault.model.Account;
import com.gaelectronica.vault.model.Transaction;
import com.gaelectronica.vault.model.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByAccountOrderByCreatedAtDesc(Account account);
    Page<Transaction> findByAccountOrderByCreatedAtDesc(Account account, Pageable pageable);

    // Filter by type
    Page<Transaction> findByAccountAndTypeOrderByCreatedAtDesc(Account account, TransactionType type, Pageable pageable);

    // Filter by date range
    @Query("SELECT t FROM Transaction t WHERE t.account = :account " +
            "AND t.createdAt >= :startDate AND t.createdAt <= :endDate " +
            "ORDER BY t.createdAt DESC")
    Page<Transaction> findByAccountAndDateRange(@Param("account") Account account,
                                                 @Param("startDate") LocalDateTime startDate,
                                                 @Param("endDate") LocalDateTime endDate,
                                                 Pageable pageable);

    // Filter by amount range
    @Query("SELECT t FROM Transaction t WHERE t.account = :account " +
            "AND t.amount >= :minAmount AND t.amount <= :maxAmount " +
            "ORDER BY t.createdAt DESC")
    Page<Transaction> findByAccountAndAmountRange(@Param("account") Account account,
                                                   @Param("minAmount") BigDecimal minAmount,
                                                   @Param("maxAmount") BigDecimal maxAmount,
                                                   Pageable pageable);

    // Filter by description (like)
    @Query("SELECT t FROM Transaction t WHERE t.account = :account " +
            "AND LOWER(t.description) LIKE LOWER(CONCAT('%', :description, '%')) " +
            "ORDER BY t.createdAt DESC")
    Page<Transaction> findByAccountAndDescription(@Param("account") Account account,
                                                   @Param("description") String description,
                                                   Pageable pageable);

    // Combined filters: type + date range + amount range + description
    @Query("SELECT t FROM Transaction t WHERE t.account = :account " +
            "AND (:type IS NULL OR t.type = :type) " +
            "AND (:startDate IS NULL OR t.createdAt >= :startDate) " +
            "AND (:endDate IS NULL OR t.createdAt <= :endDate) " +
            "AND (:minAmount IS NULL OR t.amount >= :minAmount) " +
            "AND (:maxAmount IS NULL OR t.amount <= :maxAmount) " +
            "AND (:description IS NULL OR LOWER(t.description) LIKE LOWER(CONCAT('%', :description, '%'))) " +
            "ORDER BY t.createdAt DESC")
    Page<Transaction> findByAccountWithFilters(@Param("account") Account account,
                                                @Param("type") TransactionType type,
                                                @Param("startDate") LocalDateTime startDate,
                                                @Param("endDate") LocalDateTime endDate,
                                                @Param("minAmount") BigDecimal minAmount,
                                                @Param("maxAmount") BigDecimal maxAmount,
                                                @Param("description") String description,
                                                Pageable pageable);

    // Calculate total transfer amount for a user in a date range (for limit checking)
    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t " +
            "WHERE t.account.user.id = :userId " +
            "AND t.createdAt >= :startDate AND t.createdAt <= :endDate")
    BigDecimal findTotalTransferAmountByUserAndDateRange(@Param("userId") Long userId,
                                                          @Param("startDate") LocalDateTime startDate,
                                                          @Param("endDate") LocalDateTime endDate);
}
