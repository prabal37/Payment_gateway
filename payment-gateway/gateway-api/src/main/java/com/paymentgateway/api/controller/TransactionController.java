/*
Gate way API - Payment Processing System
Authors: Prabal Ghosh
*/
package com.paymentgateway.api.controller;

import com.paymentgateway.shared.dto.PaymentRequest;
import com.paymentgateway.shared.dto.PaymentResponse;
import com.paymentgateway.api.service.TransactionProcessorService;
import com.paymentgateway.shared.model.Transaction;
import com.paymentgateway.shared.repository.TransactionRepository;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * TransactionController - REST API endpoints for payment transactions
 *
 * Endpoints:
 * - POST /api/v1/transactions - Submit payment request (sync)
 * - GET /api/v1/transactions/{id} - Retrieve transaction status
 * - GET /api/v1/transactions - List transactions (paginated)
 *
 * All endpoints require authentication (API Key / JWT)
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/transactions")
@AllArgsConstructor
@CrossOrigin(origins = "*", maxAge = 3600)
public class TransactionController {

    private final TransactionProcessorService transactionProcessorService;
    private final TransactionRepository transactionRepository;
    private final MeterRegistry meterRegistry;

    /**
     * Submit a payment transaction (synchronous)
     * SLA: P99 < 1.5s
     *
     * @param request Payment request with card and merchant details
     * @return PaymentResponse with transaction status
     */
    @PostMapping
    public ResponseEntity<PaymentResponse> submitTransaction(@Valid @RequestBody PaymentRequest request) {
        log.info("Payment request received. Merchant: {}, Amount: {}", request.getMerchantId(), request.getAmount());

        long startTime = System.currentTimeMillis();

        try {
            // Process the transaction
            PaymentResponse response = transactionProcessorService.processTransaction(request);

            // Record metrics
            long duration = System.currentTimeMillis() - startTime;
            meterRegistry.timer("transaction.processing.time").record(duration, java.util.concurrent.TimeUnit.MILLISECONDS);

            // Determine HTTP status code
            HttpStatus status = HttpStatus.CREATED;
            if ("APPROVED".equalsIgnoreCase(response.getStatus())) {
                meterRegistry.counter("transaction.approved").increment();
                status = HttpStatus.CREATED;
            } else if ("DECLINED".equalsIgnoreCase(response.getStatus())) {
                meterRegistry.counter("transaction.declined").increment();
                status = HttpStatus.OK;
            } else if ("FAILED".equalsIgnoreCase(response.getStatus()) ||
                      "ERROR".equalsIgnoreCase(response.getStatus())) {
                meterRegistry.counter("transaction.failed").increment();
                status = HttpStatus.INTERNAL_SERVER_ERROR;
            }

            log.info("Transaction processed. Status: {}, Duration: {}ms",
                    response.getStatus(), duration);

            return ResponseEntity.status(status).body(response);

        } catch (Exception e) {
            log.error("Error processing transaction", e);
            meterRegistry.counter("transaction.error").increment();

            PaymentResponse errorResponse = PaymentResponse.builder()
                    .status("ERROR")
                    .errorMessage(e.getMessage())
                    .createdAt(LocalDateTime.now())
                    .build();

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * Retrieve transaction status by transaction ID
     */
    @GetMapping("/{transactionId}")
    public ResponseEntity<PaymentResponse> getTransaction(@PathVariable String transactionId) {
        log.info("Retrieving transaction: {}", transactionId);

        Optional<Transaction> transaction = transactionRepository.findByTransactionId(transactionId);

        if (transaction.isEmpty()) {
            log.warn("Transaction not found: {}", transactionId);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        Transaction txn = transaction.get();
        PaymentResponse response = PaymentResponse.builder()
                .transactionId(txn.getTransactionId())
                .merchantId(txn.getMerchantId())
                .amount(txn.getAmount())
                .currency(txn.getCurrency())
                .status(txn.getStatus().name())
                .processorName(txn.getProcessorName())
                .processorReference(txn.getProcessorReference())
                .authCode(txn.getProcessorAuthCode())
                .responseCode(txn.getResponseCode())
                .responseMessage(txn.getResponseMessage())
                .fraudScore(txn.getFraudScore())
                .isFraud(txn.getIsFraud())
                .cardLastFour(txn.getCardLastFour())
                .processedAt(txn.getProcessedAt())
                .createdAt(txn.getCreatedAt())
                .build();

        return ResponseEntity.ok(response);
    }

    /**
     * List transactions for a merchant (paginated)
     */
    @GetMapping
    public ResponseEntity<Page<Transaction>> listTransactions(
            @RequestParam String merchantId,
            @RequestParam(required = false) String status,
            Pageable pageable) {
        log.info("Listing transactions for merchant: {}", merchantId);

        Page<Transaction> transactions;

        if (status != null && !status.isEmpty()) {
            try {
                Transaction.TransactionStatus txnStatus = Transaction.TransactionStatus.valueOf(status.toUpperCase());
                transactions = transactionRepository.findByMerchantIdAndStatus(merchantId, txnStatus, pageable);
            } catch (IllegalArgumentException e) {
                log.warn("Invalid transaction status: {}", status);
                return ResponseEntity.badRequest().build();
            }
        } else {
            transactions = transactionRepository.findByMerchantId(merchantId, pageable);
        }

        return ResponseEntity.ok(transactions);
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Payment Gateway API is healthy");
    }
}
