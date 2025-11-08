package com.paymentgateway.shared.repository;

import com.paymentgateway.shared.model.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * TransactionRepository - Data access layer for Transaction entities
 */
@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    java.util.Optional<Transaction> findByTransactionId(String transactionId);

    Page<Transaction> findByMerchantId(String merchantId, Pageable pageable);

    Page<Transaction> findByMerchantIdAndStatus(String merchantId, Transaction.TransactionStatus status, Pageable pageable);

    @Query("SELECT t FROM Transaction t WHERE t.merchantId = :merchantId AND t.createdAt >= :startDate AND t.createdAt <= :endDate")
    Page<Transaction> findTransactionsByDateRange(
            @Param("merchantId") String merchantId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);

    Page<Transaction> findByStatus(Transaction.TransactionStatus status, Pageable pageable);

    List<Transaction> findByBatchIdAndStatus(String batchId, Transaction.TransactionStatus status);

    @Query("SELECT t FROM Transaction t WHERE t.isFraud = true AND t.createdAt >= :startDate")
    List<Transaction> findFraudulentTransactions(@Param("startDate") LocalDateTime startDate);

    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.merchantId = :merchantId AND t.createdAt >= :startDate AND t.status = 'APPROVED'")
    long countApprovedTransactionsSince(
            @Param("merchantId") String merchantId,
            @Param("startDate") LocalDateTime startDate);
}
