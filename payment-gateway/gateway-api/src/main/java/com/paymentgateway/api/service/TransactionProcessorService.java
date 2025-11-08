package com.paymentgateway.api.service;

import com.paymentgateway.shared.dto.PaymentRequest;
import com.paymentgateway.shared.dto.PaymentResponse;
import com.paymentgateway.shared.model.Transaction;
import com.paymentgateway.shared.repository.TransactionRepository;
import com.paymentgateway.shared.service.*;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * TransactionProcessorService - Orchestrates payment transaction processing for sync path
 *
 * Flow:
 * 1. Call Shared Services (Validator, Fraud, Merchant SOR, Tokenization)
 * 2. Route to appropriate formatter based on processor preference
 * 3. Send to connector for processor communication
 * 4. Store transaction result in database
 *
 * Target SLA: P99 < 1.5s
 */
@Slf4j
@Service
@AllArgsConstructor
public class TransactionProcessorService {

    private final TransactionRepository transactionRepository;
    private final ValidatorService validatorService;
    private final FraudScoringService fraudScoringService;
    private final MerchantSORService merchantSORService;
    private final TokenizationVaultService tokenizationVaultService;
    private final RouterService routerService;

    /**
     * Processes a synchronous payment request
     * SLA: P99 < 1.5s
     */
    public PaymentResponse processTransaction(PaymentRequest request) {
        long startTime = System.currentTimeMillis();
        Transaction transaction = null;

        try {
            // 1. VALIDATION
            log.info("Processing transaction for merchant: {}", request.getMerchantId());

            List<String> validationErrors = validatorService.validate(request);
            if (!validationErrors.isEmpty()) {
                log.warn("Validation failed for transaction: {}", validationErrors);
                return buildErrorResponse(request, validationErrors.toString(),
                        Transaction.TransactionStatus.FAILED);
            }

            // 2. MERCHANT AUTHORIZATION
            // In production: validate API key, authentication
            if (!merchantSORService.isMerchantActive(request.getMerchantId())) {
                log.warn("Merchant not active: {}", request.getMerchantId());
                return buildErrorResponse(request, "Merchant not active",
                        Transaction.TransactionStatus.FAILED);
            }

            // 3. AMOUNT VALIDATION AGAINST MERCHANT LIMITS
            if (!merchantSORService.canProcessAmount(request.getMerchantId(),
                    request.getAmount().longValue())) {
                log.warn("Transaction amount exceeds merchant limits");
                return buildErrorResponse(request, "Amount exceeds merchant limits",
                        Transaction.TransactionStatus.FAILED);
            }

            // 4. FRAUD SCORING
            double fraudScore = fraudScoringService.scoreFraud(request, request.getMerchantId());
            boolean isFraud = fraudScoringService.isFraud(fraudScore);

            if (isFraud) {
                log.warn("Transaction flagged as fraud. Score: {}", fraudScore);
                return buildFraudResponse(request, fraudScore);
            }

            // 5. TOKENIZATION
            String cardToken = tokenizationVaultService.tokenizeCard(
                    request.getCardNumber(), request.getCardholderName());
            String cardLastFour = request.getCardNumber().substring(
                    request.getCardNumber().length() - 4);

            // 6. CREATE TRANSACTION RECORD
            String transactionId = generateTransactionId();
            transaction = Transaction.builder()
                    .transactionId(transactionId)
                    .merchantId(request.getMerchantId())
                    .amount(request.getAmount())
                    .currency(request.getCurrency())
                    .status(Transaction.TransactionStatus.SUBMITTED)
                    .cardToken(cardToken)
                    .cardLastFour(cardLastFour)
                    .fraudScore(fraudScore)
                    .isFraud(false)
                    .createdAt(LocalDateTime.now())
                    .build();

            transaction = transactionRepository.save(transaction);
            log.info("Transaction created: {}", transactionId);

            // 7. ROUTE TO FORMATTER & CONNECTOR
            String processorName = merchantSORService.getPreferredProcessor(request.getMerchantId());
            if (processorName == null) {
                processorName = request.getProcessorPreference() != null ?
                        request.getProcessorPreference() : "FirstData";
            }

            log.info("Routing transaction to processor: {}", processorName);
            PaymentResponse response = routerService.routeAndProcess(request, transaction, processorName);

            // 8. UPDATE TRANSACTION WITH PROCESSOR RESPONSE
            transaction.setStatus(Transaction.TransactionStatus.PROCESSING);
            transaction.setProcessorName(processorName);
            transaction.setProcessorReference(response.getProcessorReference());
            transaction.setResponseCode(response.getResponseCode());
            transaction.setResponseMessage(response.getResponseMessage());
            transaction.setProcessedAt(LocalDateTime.now());

            if ("APPROVED".equalsIgnoreCase(response.getStatus())) {
                transaction.setStatus(Transaction.TransactionStatus.APPROVED);
            } else if ("DECLINED".equalsIgnoreCase(response.getStatus())) {
                transaction.setStatus(Transaction.TransactionStatus.DECLINED);
            } else {
                transaction.setStatus(Transaction.TransactionStatus.FAILED);
            }

            transaction = transactionRepository.save(transaction);

            // 9. LOG SLA
            long duration = System.currentTimeMillis() - startTime;
            if (duration > 1500) {
                log.warn("Transaction processing exceeded SLA: {}ms", duration);
            } else {
                log.debug("Transaction processed in {}ms", duration);
            }

            return response;

        } catch (Exception e) {
            log.error("Error processing transaction", e);

            if (transaction != null) {
                transaction.setStatus(Transaction.TransactionStatus.ERROR);
                transaction.setResponseMessage(e.getMessage());
                transactionRepository.save(transaction);
            }

            return buildErrorResponse(request, e.getMessage(), Transaction.TransactionStatus.ERROR);
        }
    }

    /**
     * Builds error response
     */
    private PaymentResponse buildErrorResponse(PaymentRequest request, String errorMessage,
                                               Transaction.TransactionStatus status) {
        return PaymentResponse.builder()
                .transactionId(generateTransactionId())
                .merchantId(request.getMerchantId())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .status(status.name())
                .errorMessage(errorMessage)
                .createdAt(LocalDateTime.now())
                .build();
    }

    /**
     * Builds fraud response
     */
    private PaymentResponse buildFraudResponse(PaymentRequest request, double fraudScore) {
        return PaymentResponse.builder()
                .transactionId(generateTransactionId())
                .merchantId(request.getMerchantId())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .status(Transaction.TransactionStatus.FAILED.name())
                .fraudScore(fraudScore)
                .isFraud(true)
                .errorMessage("Transaction flagged as fraudulent")
                .createdAt(LocalDateTime.now())
                .build();
    }

    /**
     * Generates unique transaction ID
     */
    private String generateTransactionId() {
        return "TXN-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
