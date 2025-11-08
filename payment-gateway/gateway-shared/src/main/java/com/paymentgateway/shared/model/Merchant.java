package com.paymentgateway.shared.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Merchant entity - Source of Record (SOR) for merchant information.
 * Contains merchant details, credentials, and configuration.
 */
@Entity
@Table(name = "merchants", indexes = {
        @Index(name = "idx_merchant_code", columnList = "merchant_code"),
        @Index(name = "idx_merchant_name", columnList = "merchant_name")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Merchant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "merchant_code", unique = true, nullable = false)
    private String merchantCode;

    @Column(name = "merchant_id", unique = true, nullable = false)
    private String merchantId;

    @Column(name = "merchant_name", nullable = false)
    private String merchantName;

    @Column(name = "contact_email", nullable = false)
    private String contactEmail;

    @Column(name = "contact_phone")
    private String contactPhone;

    @Column(name = "api_key", nullable = false)
    private String apiKey;

    @Column(name = "api_secret", nullable = false)
    private String apiSecret;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private MerchantStatus status;

    @Column(name = "preferred_processor")
    private String preferredProcessor;

    @Column(name = "daily_limit")
    private Long dailyLimit;

    @Column(name = "transaction_limit")
    private Long transactionLimit;

    @Column(name = "fraud_threshold")
    private Double fraudThreshold;

    @Column(name = "enable_batch_processing")
    private Boolean enableBatchProcessing;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public enum MerchantStatus {
        ACTIVE, INACTIVE, SUSPENDED, PENDING_VERIFICATION
    }
}
