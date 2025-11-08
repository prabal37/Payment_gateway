package com.paymentgateway.batch.service;

import com.paymentgateway.shared.dto.PaymentRequest;
import com.paymentgateway.shared.model.Merchant;
import com.paymentgateway.shared.service.MerchantSORService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.util.*;

/**
 * BatchUploadService - Handles batch file uploads and publishes to Kafka
 *
 * Flow:
 * 1. Receive batch file (CSV format)
 * 2. Parse and validate transactions
 * 3. Publish to Kafka topic: batch.transactions (30 partitions)
 * 4. Return 202 Accepted
 *
 * Kafka topic configuration:
 * - Topic: batch.transactions
 * - Partitions: 30
 * - Replication Factor: 3
 * - Retention: 7 days
 */
@Slf4j
@Service
@AllArgsConstructor
public class BatchUploadService {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final MerchantSORService merchantSORService;
    private final com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    public static final String BATCH_TRANSACTIONS_TOPIC = "batch.transactions";
    public static final String BATCH_TRANSACTIONS_DLQ_TOPIC = "batch.transactions.dlq";

    /**
     * Processes batch file upload
     * Returns 202 Accepted immediately
     *
     * @param file CSV file containing transactions
     * @param merchantId Merchant submitting the batch
     * @return Batch ID for tracking
     */
    public String processBatchUpload(MultipartFile file, String merchantId) {
        String batchId = generateBatchId();
        log.info("Processing batch upload. Batch ID: {}, Merchant: {}, File size: {} bytes",
                batchId, merchantId, file.getSize());

        try {
            // Verify merchant supports batch processing
            if (!merchantSORService.supportsBatchProcessing(merchantId)) {
                throw new RuntimeException("Merchant does not support batch processing");
            }

            // Parse CSV file
            List<PaymentRequest> transactions = parseCsvFile(file, merchantId);
            log.info("Parsed {} transactions from batch file", transactions.size());

            // Publish to Kafka asynchronously
            publishToKafka(transactions, batchId, merchantId);

            log.info("Batch {} submitted successfully with {} transactions", batchId, transactions.size());
            return batchId;

        } catch (Exception e) {
            log.error("Error processing batch upload", e);
            throw new RuntimeException("Batch processing failed: " + e.getMessage(), e);
        }
    }

    /**
     * Parses CSV file and returns list of PaymentRequests
     *
     * Expected CSV format:
     * card_number,expiry_month,expiry_year,cvv,cardholder_name,amount,currency,description,customer_email
     */
    private List<PaymentRequest> parseCsvFile(MultipartFile file, String merchantId) throws Exception {
        List<PaymentRequest> transactions = new ArrayList<>();

        try (Reader reader = new InputStreamReader(file.getInputStream())) {
            CSVFormat csvFormat = CSVFormat.DEFAULT
                    .withHeader("card_number", "expiry_month", "expiry_year", "cvv",
                               "cardholder_name", "amount", "currency", "description", "customer_email")
                    .withTrim();

            CSVParser csvParser = new CSVParser(reader, csvFormat);

            for (CSVRecord record : csvParser) {
                try {
                    PaymentRequest request = PaymentRequest.builder()
                            .merchantId(merchantId)
                            .cardNumber(record.get("card_number").trim())
                            .expiryMonth(record.get("expiry_month").trim())
                            .expiryYear(record.get("expiry_year").trim())
                            .cvv(record.get("cvv").trim())
                            .cardholderName(record.get("cardholder_name").trim())
                            .amount(new BigDecimal(record.get("amount")))
                            .currency(record.get("currency").trim())
                            .description(record.get("description").trim())
                            .customerEmail(record.get("customer_email").trim())
                            .build();

                    transactions.add(request);

                } catch (Exception e) {
                    log.warn("Error parsing CSV record: {}", e.getMessage());
                    // Continue with next record
                }
            }
        }

        if (transactions.isEmpty()) {
            throw new RuntimeException("No valid transactions found in batch file");
        }

        return transactions;
    }

    /**
     * Publishes transactions to Kafka
     * Uses batch ID as partition key to keep batch together
     */
    private void publishToKafka(List<PaymentRequest> transactions, String batchId, String merchantId) {
        log.info("Publishing {} transactions to Kafka topic: {}", transactions.size(), BATCH_TRANSACTIONS_TOPIC);

        for (PaymentRequest transaction : transactions) {
            try {
                String payload = objectMapper.writeValueAsString(transaction);

                // Use batch ID as key to route to same partition
                kafkaTemplate.send(BATCH_TRANSACTIONS_TOPIC, batchId, payload)
                        .whenComplete((result, ex) -> {
                            if (ex == null) {
                                log.debug("Transaction published to Kafka. Offset: {}",
                                        result.getRecordMetadata().offset());
                            } else {
                                log.error("Failed to publish transaction to Kafka", ex);
                                // Optionally retry or send to DLQ
                            }
                        });

            } catch (Exception e) {
                log.error("Error serializing transaction for Kafka", e);
            }
        }
    }

    /**
     * Publishes failed transaction to Dead Letter Queue
     */
    public void sendToDeadLetterQueue(PaymentRequest request, String reason) {
        try {
            String payload = objectMapper.writeValueAsString(request);
            kafkaTemplate.send(BATCH_TRANSACTIONS_DLQ_TOPIC, request.getMerchantId(), payload)
                    .whenComplete((result, ex) -> {
                        if (ex == null) {
                            log.warn("Transaction sent to DLQ. Reason: {}", reason);
                        } else {
                            log.error("Failed to send transaction to DLQ", ex);
                        }
                    });
        } catch (Exception e) {
            log.error("Error sending to DLQ", e);
        }
    }

    /**
     * Generates unique batch ID
     */
    private String generateBatchId() {
        return "BATCH-" + System.currentTimeMillis() + "-" +
               UUID.randomUUID().toString().substring(0, 8);
    }
}
