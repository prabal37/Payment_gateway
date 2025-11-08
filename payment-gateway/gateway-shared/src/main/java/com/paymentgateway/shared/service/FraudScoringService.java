package com.paymentgateway.shared.service;

import com.paymentgateway.shared.dto.PaymentRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * FraudScoringService - Performs fraud detection and scoring on payment requests.
 * Target latency: 80-150ms
 *
 * Scoring factors:
 * - Transaction amount vs merchant average
 * - Geographic inconsistencies (if available)
 * - Card velocity (frequency of use)
 * - Merchant fraud threshold
 */
@Slf4j
@Service
public class FraudScoringService {

    // Fraud score threshold: 0.0 (no fraud risk) to 1.0 (definite fraud)
    private static final double HIGH_FRAUD_THRESHOLD = 0.8;
    private static final double MEDIUM_FRAUD_THRESHOLD = 0.5;

    /**
     * Scores a payment request for fraud risk
     * @param request PaymentRequest to score
     * @param merchantId Merchant ID for context
     * @return Fraud score between 0.0 and 1.0
     */
    public double scoreFraud(PaymentRequest request, String merchantId) {
        long startTime = System.currentTimeMillis();
        double fraudScore = 0.0;

        try {
            // Score based on amount (simplified logic)
            fraudScore += scoreByAmount(request.getAmount().doubleValue());

            // Score based on card last 4 digits (in production, would check velocity)
            fraudScore += scoreByCardVelocity(request.getCardNumber());

            // Score based on merchant profile (would query real merchant data in production)
            fraudScore += scoreByMerchantProfile(merchantId);

            // Normalize score to 0-1 range
            fraudScore = Math.min(1.0, fraudScore / 3.0);

            long duration = System.currentTimeMillis() - startTime;
            if (duration > 150) {
                log.warn("Fraud scoring service exceeded SLA: {}ms", duration);
            }

        } catch (Exception e) {
            log.error("Error during fraud scoring", e);
            // On error, return medium fraud score to be safe
            fraudScore = MEDIUM_FRAUD_THRESHOLD;
        }

        return fraudScore;
    }

    /**
     * Determines if transaction should be flagged as fraud based on score
     */
    public boolean isFraud(double fraudScore) {
        return fraudScore >= HIGH_FRAUD_THRESHOLD;
    }

    /**
     * Determines if transaction needs manual review
     */
    public boolean needsManualReview(double fraudScore) {
        return fraudScore >= MEDIUM_FRAUD_THRESHOLD && fraudScore < HIGH_FRAUD_THRESHOLD;
    }

    /**
     * Score based on transaction amount
     */
    private double scoreByAmount(double amount) {
        // Unusual amounts score higher
        if (amount > 10000) {
            return 0.3; // High amount
        } else if (amount > 5000) {
            return 0.15;
        }
        return 0.0;
    }

    /**
     * Score based on card velocity
     * In production: check transaction frequency, time between transactions, etc.
     */
    private double scoreByCardVelocity(String cardNumber) {
        // Placeholder: In production, would query card velocity from database
        // For demo, return low score
        return 0.0;
    }

    /**
     * Score based on merchant profile
     * In production: check merchant history, chargeback rate, etc.
     */
    private double scoreByMerchantProfile(String merchantId) {
        // Placeholder: In production, would query merchant profile
        // For demo, return low score
        return 0.0;
    }
}
