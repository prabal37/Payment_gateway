package com.paymentgateway.shared.repository;

import com.paymentgateway.shared.model.Merchant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * MerchantRepository - Data access layer for Merchant entities
 */
@Repository
public interface MerchantRepository extends JpaRepository<Merchant, Long> {

    Optional<Merchant> findByMerchantId(String merchantId);

    Optional<Merchant> findByMerchantCode(String merchantCode);

    Optional<Merchant> findByApiKey(String apiKey);
}
