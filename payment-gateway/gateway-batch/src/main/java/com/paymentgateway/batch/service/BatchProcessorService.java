package com.paymentgateway.batch.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.paymentgateway.router.service.RouterService;
import com.paymentgateway.shared.dto.PaymentRequest;
import com.paymentgateway.shared.dto.PaymentResponse;
import com.paymentgateway.shared.model.Transaction;
import com.paymentgateway.shared.repository.TransactionRepository;
import com.paymentgateway.shared.service.*;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * BatchProcessorService - Processes batch transactions from Kafka
 *
 * Configuration:
 * - Kafka Topic: batch.transactions (30 partitions)
 * - Consumer Group: batch-processor-group
 * - Consumers: 30-40 instances
 * - Throughput: ~2,000 TPS
 *
 * Processing Flow:
 * 1. Listen to batch.transactions topic
 * 2. Validate transaction using shared services
 * 3. Route to appropriate formatter/connector
 * 4. Store result in database
 * 5. On failure, send to DLQ for retry
 */
@Slf4j
@Service
@AllArgsConstructor
public class BatchProcessorService {

    private final TransactionRepository transactionRepository;
    private final ValidatorService validatorService;
    private final FraudScoringService fraudScoringService;
    private final MerchantSORService merchantSORService;
    private final TokenizationVaultService tokenizationVaultService;
    private final BatchUploadService batchUploadService;
    private final ObjectMapper objectMapper;
    private final RouterService routerService;

    /**
     * Processes messages from batch.transactions topic
     * Configured as consumer group for distributed processing
     *
     * @param message Serialized PaymentRequest
     * @param partition Kafka partition
     * @param offset Kafka offset
     */
    @KafkaListener(
            topics = BatchUploadService.BATCH_TRANSACTIONS_TOPIC,
            groupId = "batch-processor-group",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void processBatchTransaction(@Payload String message) {

        log.info("Processing batch transaction from Kafka topic: {}", BatchUploadService.BATCH_TRANSACTIONS_TOPIC);

        try {
            // Deserialize message
            PaymentRequest request = objectMapper.readValue(message, PaymentRequest.class);

            // Process the transaction
            processSingleTransaction(request);

        } catch (Exception e) {
            log.error("Error processing batch transaction", e);
            // Error handling will be implemented in a separate DLQ handler
        }
    }

    /**
     * Processes a single batch transaction
     */
    private void processSingleTransaction(PaymentRequest request) {
        String merchantId = request.getMerchantId();
        log.info("Processing batch transaction. Merchant: {}, Amount: {}", merchantId, request.getAmount());

        try {
            // 1. VALIDATION
            List<String> validationErrors = validatorService.validate(request);
            if (!validationErrors.isEmpty()) {
                log.warn("Batch transaction validation failed: {}", validationErrors);
                createFailedTransaction(request, "Validation failed: " + validationErrors,
                        Transaction.TransactionStatus.FAILED);
                batchUploadService.sendToDeadLetterQueue(request, "Validation failed");
                return;
            }

            // 2. MERCHANT CHECK
            if (!merchantSORService.isMerchantActive(merchantId)) {
                log.warn("Merchant not active: {}", merchantId);
                createFailedTransaction(request, "Merchant not active",
                        Transaction.TransactionStatus.FAILED);
                batchUploadService.sendToDeadLetterQueue(request, "Merchant not active");
                return;
            }

            // 3. AMOUNT VALIDATION
            if (!merchantSORService.canProcessAmount(merchantId, request.getAmount().longValue())) {
                log.warn("Amount exceeds merchant limits");
                createFailedTransaction(request, "Amount exceeds merchant limits",
                        Transaction.TransactionStatus.FAILED);
                batchUploadService.sendToDeadLetterQueue(request, "Amount exceeds limits");
                return;
            }

            // 4. FRAUD SCORING
            double fraudScore = fraudScoringService.scoreFraud(request, merchantId);
            boolean isFraud = fraudScoringService.isFraud(fraudScore);

            if (isFraud) {
                log.warn("Batch transaction flagged as fraud. Score: {}", fraudScore);
                createFailedTransaction(request, "Transaction flagged as fraudulent",
                        Transaction.TransactionStatus.FAILED);
                batchUploadService.sendToDeadLetterQueue(request, "Fraud detected");
                return;
            }

            // 5. TOKENIZATION
            String cardToken = tokenizationVaultService.tokenizeCard(
                    request.getCardNumber(), request.getCardholderName());
            String cardLastFour = request.getCardNumber().substring(
                    request.getCardNumber().length() - 4);

            // 6. CREATE TRANSACTION RECORD
            String transactionId = generateTransactionId();
            Transaction transaction = Transaction.builder()
                    .transactionId(transactionId)
                    .merchantId(merchantId)
                    .amount(request.getAmount())
                    .currency(request.getCurrency())
                    .status(Transaction.TransactionStatus.PROCESSING)
                    .cardToken(cardToken)
                    .cardLastFour(cardLastFour)
                    .fraudScore(fraudScore)
                    .isFraud(false)
                    .isBatchProcessed(true)
                    .createdAt(LocalDateTime.now())
                    .build();

            transaction = transactionRepository.save(transaction);
            log.info("Batch transaction created: {}", transactionId);

            // 7. ROUTE TO PROCESSOR using RouterService
            // RouterService handles processor selection, formatting, and connector communication
            PaymentResponse response = routerService.routeAndProcess(request, merchantId, true);

            // 8. UPDATE TRANSACTION WITH RESULT
            transaction.setStatus(getTransactionStatus(response.getStatus()));
            transaction.setProcessorName(response.getProcessorName());
            transaction.setProcessorReference(response.getProcessorReference());
            transaction.setResponseCode(response.getResponseCode());
            transaction.setResponseMessage(response.getResponseMessage());
            transaction.setProcessedAt(LocalDateTime.now());

            transaction = transactionRepository.save(transaction);
            log.info("Batch transaction processed. Status: {}", response.getStatus());

        } catch (Exception e) {
            log.error("Error processing batch transaction", e);
            createFailedTransaction(request, e.getMessage(), Transaction.TransactionStatus.ERROR);
            batchUploadService.sendToDeadLetterQueue(request, "Processing error: " + e.getMessage());
        }
    }

    /**
     * Simulates processor call (placeholder for actual routing)
     */
    private PaymentResponse simulateProcessorCall(PaymentRequest request, String processorName) {
        return PaymentResponse.builder()
                .status("APPROVED")
                .processorName(processorName)
                .processorReference("BATCH-" + System.nanoTime())
                .authCode(String.format("%06d", System.currentTimeMillis() % 1000000))
                .responseCode("00")
                .responseMessage("APPROVED")
                .processedAt(LocalDateTime.now())
                .build();
    }

    /**
     * Creates failed transaction record
     */
    private void createFailedTransaction(PaymentRequest request, String errorMessage,
                                        Transaction.TransactionStatus status) {
        try {
            String transactionId = generateTransactionId();
            Transaction transaction = Transaction.builder()
                    .transactionId(transactionId)
                    .merchantId(request.getMerchantId())
                    .amount(request.getAmount())
                    .currency(request.getCurrency())
                    .status(status)
                    .responseMessage(errorMessage)
                    .isBatchProcessed(true)
                    .createdAt(LocalDateTime.now())
                    .build();

            transactionRepository.save(transaction);
        } catch (Exception e) {
            log.error("Error creating failed transaction record", e);
        }
    }

    /**
     * Converts response status to transaction status
     */
    private Transaction.TransactionStatus getTransactionStatus(String responseStatus) {
        if ("APPROVED".equalsIgnoreCase(responseStatus)) {
            return Transaction.TransactionStatus.APPROVED;
        } else if ("DECLINED".equalsIgnoreCase(responseStatus)) {
            return Transaction.TransactionStatus.DECLINED;
        }
        return Transaction.TransactionStatus.FAILED;
    }

    /**
     * Generates unique transaction ID
     */
    private String generateTransactionId() {
        return "TXN-" + System.currentTimeMillis() + "-" +
               java.util.UUID.randomUUID().toString().substring(0, 8);
    }
}
