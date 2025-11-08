package com.paymentgateway.shared.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Transaction entity representing a payment transaction.
 * Stores all transaction details including merchant, amount, status, and processor info.
 */
@Entity
@Table(name = "transactions", indexes = {
        @Index(name = "idx_merchant_id", columnList = "merchant_id"),
        @Index(name = "idx_transaction_id", columnList = "transaction_id"),
        @Index(name = "idx_created_at", columnList = "created_at")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_id", unique = true, nullable = false)
    private String transactionId;

    @Column(name = "merchant_id", nullable = false)
    private String merchantId;

    @Column(name = "amount", nullable = false)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TransactionStatus status;

    @Column(name = "card_token")
    private String cardToken;

    @Column(name = "card_last_four")
    private String cardLastFour;

    @Column(name = "processor_name")
    private String processorName;

    @Column(name = "processor_reference")
    private String processorReference;

    @Column(name = "processor_auth_code")
    private String processorAuthCode;

    @Column(name = "response_code")
    private String responseCode;

    @Column(name = "response_message")
    private String responseMessage;

    @Column(name = "fraud_score")
    private Double fraudScore;

    @Column(name = "is_fraud")
    private Boolean isFraud;

    @Column(name = "validation_errors", columnDefinition = "TEXT")
    private String validationErrors;

    @Column(name = "batch_id")
    private String batchId;

    @Column(name = "is_batch_processed")
    private Boolean isBatchProcessed;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    public enum TransactionStatus {
        PENDING, SUBMITTED, PROCESSING, APPROVED, DECLINED, FAILED, CANCELLED, ERROR
    }
}
