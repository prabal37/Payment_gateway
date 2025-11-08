package com.paymentgateway.shared.service;

import com.paymentgateway.shared.model.Merchant;
import com.paymentgateway.shared.repository.MerchantRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * MerchantSORService - Source of Record (SOR) for merchant information.
 * Target latency: 10-30ms
 *
 * Provides:
 * - Merchant lookup and validation
 * - Merchant configuration retrieval
 * - Daily/transaction limit validation
 * - Processor preferences
 */
@Slf4j
@Service
@AllArgsConstructor
public class MerchantSORService {

    private final MerchantRepository merchantRepository;

    /**
     * Retrieves merchant by ID
     * @param merchantId Merchant identifier
     * @return Merchant if found, null otherwise
     */
    public Merchant getMerchant(String merchantId) {
        long startTime = System.currentTimeMillis();

        try {
            Merchant merchant = merchantRepository.findByMerchantId(merchantId).orElse(null);

            long duration = System.currentTimeMillis() - startTime;
            if (duration > 30) {
                log.warn("Merchant SOR lookup exceeded SLA: {}ms", duration);
            }

            return merchant;

        } catch (Exception e) {
            log.error("Error retrieving merchant: {}", merchantId, e);
            return null;
        }
    }

    /**
     * Validates merchant is active and in good standing
     */
    public boolean isMerchantActive(String merchantId) {
        Merchant merchant = getMerchant(merchantId);
        return merchant != null && Merchant.MerchantStatus.ACTIVE.equals(merchant.getStatus());
    }

    /**
     * Validates merchant is allowed to process transactions
     */
    public boolean isMerchantAuthorized(String merchantId, String apiKey) {
        Merchant merchant = getMerchant(merchantId);
        if (merchant == null) {
            return false;
        }

        // Verify API key matches
        boolean isAuthorized = merchant.getApiKey().equals(apiKey);

        if (!isAuthorized) {
            log.warn("Unauthorized merchant access attempt: {}", merchantId);
        }

        return isAuthorized;
    }

    /**
     * Checks if merchant can process transaction of given amount
     */
    public boolean canProcessAmount(String merchantId, long amount) {
        Merchant merchant = getMerchant(merchantId);
        if (merchant == null) {
            return false;
        }

        // Check transaction limit
        if (merchant.getTransactionLimit() != null && amount > merchant.getTransactionLimit()) {
            log.debug("Transaction exceeds merchant limit: {} > {}", amount, merchant.getTransactionLimit());
            return false;
        }

        // Check daily limit (simplified - in production, query transaction sum for today)
        if (merchant.getDailyLimit() != null && amount > merchant.getDailyLimit()) {
            log.debug("Transaction exceeds merchant daily limit: {} > {}", amount, merchant.getDailyLimit());
            return false;
        }

        return true;
    }

    /**
     * Gets merchant's preferred payment processor
     */
    public String getPreferredProcessor(String merchantId) {
        Merchant merchant = getMerchant(merchantId);
        if (merchant != null && merchant.getPreferredProcessor() != null) {
            return merchant.getPreferredProcessor();
        }
        // Default processor if not specified
        return "FirstData";
    }

    /**
     * Gets merchant's fraud threshold
     */
    public Double getFraudThreshold(String merchantId) {
        Merchant merchant = getMerchant(merchantId);
        if (merchant != null && merchant.getFraudThreshold() != null) {
            return merchant.getFraudThreshold();
        }
        // Default fraud threshold
        return 0.7;
    }

    /**
     * Checks if merchant supports batch processing
     */
    public boolean supportsBatchProcessing(String merchantId) {
        Merchant merchant = getMerchant(merchantId);
        return merchant != null && Boolean.TRUE.equals(merchant.getEnableBatchProcessing());
    }

    /**
     * Creates or updates a merchant
     */
    public Merchant createOrUpdateMerchant(Merchant merchant) {
        return merchantRepository.save(merchant);
    }
}
