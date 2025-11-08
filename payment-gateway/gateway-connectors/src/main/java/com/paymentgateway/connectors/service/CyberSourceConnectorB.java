package com.paymentgateway.connectors.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.paymentgateway.shared.dto.PaymentResponse;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Random;

/**
 * CyberSourceConnectorB - Communicates with CyberSource payment processor
 *
 * Protocol: HTTPS REST API
 * Endpoint: https://api.cyberource.com/v2/charges
 * Authentication: OAuth token-based
 * Latency: ~150-250ms
 *
 * This implementation simulates the actual HTTPS REST calls.
 * In production, replace with RestTemplate or WebClient.
 */
@Slf4j
@Service
@AllArgsConstructor
public class CyberSourceConnectorB implements PaymentConnector {

    private final ObjectMapper objectMapper;

    @Value("${payment-gateway.processors.cybersource.api-key:sk_test_xxxxx}")
    private String apiKey;

    @Value("${payment-gateway.processors.cybersource.endpoint:https://api.cybersource.com}")
    private String endpoint;

    @Value("${payment-gateway.processors.cybersource.timeout-ms:30000}")
    private long timeoutMs;

    private static final Random random = new Random();

    @Override
    public PaymentResponse send(String formattedRequest) {
        log.info("Sending JSON request to CyberSource at {}", endpoint);

        try {
            // Parse the incoming JSON request
            JsonNode requestNode = objectMapper.readTree(formattedRequest);

            // Simulate HTTPS REST call
            // In production: use RestTemplate or WebClient
            // POST /v2/charges with OAuth bearer token
            simulateNetworkDelay(150, 250);

            // Simulate CyberSource response
            PaymentResponse response = simulateCyberSourceResponse(requestNode);

            log.info("CyberSource response received: {}", response.getStatus());
            return response;

        } catch (Exception e) {
            log.error("CyberSource connector error", e);
            return buildErrorResponse("CyberSource connection failed: " + e.getMessage());
        }
    }

    @Override
    public String getConnectorType() {
        return "B";
    }

    @Override
    public String getProcessorName() {
        return "CyberSource";
    }

    @Override
    public boolean isAvailable() {
        log.debug("Checking CyberSource availability");
        try {
            // In production: implement actual health check endpoint
            // GET /v2/health or similar
            // For now, simulate as always available
            return true;
        } catch (Exception e) {
            log.warn("CyberSource unavailable: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Simulates CyberSource API response
     */
    private PaymentResponse simulateCyberSourceResponse(JsonNode requestNode) {
        try {
            // Extract amount from JSON
            JsonNode amountInfo = requestNode.path("amountInformation");
            String totalAmount = amountInfo.path("totalAmount").asText("0");

            // Simulate decline for amounts > 5000
            long amount = (long) Double.parseDouble(totalAmount);
            if (amount > 5000) {
                return PaymentResponse.builder()
                        .status("DECLINED")
                        .processorName("CyberSource")
                        .processorReference("CS-" + System.nanoTime())
                        .responseCode("02")  // Declined
                        .responseMessage("Transaction declined by issuer")
                        .build();
            }

            // Otherwise approve
            return PaymentResponse.builder()
                    .status("APPROVED")
                    .processorName("CyberSource")
                    .processorReference("CS-" + System.nanoTime())
                    .authCode(String.format("%06d", random.nextInt(1000000)))
                    .responseCode("00")  // Success
                    .responseMessage("Transaction processed successfully")
                    .processedAt(LocalDateTime.now())
                    .build();

        } catch (Exception e) {
            log.error("Error parsing CyberSource response", e);
            return buildErrorResponse("Failed to parse CyberSource response");
        }
    }

    /**
     * Simulates network delay
     */
    private void simulateNetworkDelay(int minMs, int maxMs) throws InterruptedException {
        int delay = minMs + random.nextInt(maxMs - minMs + 1);
        Thread.sleep(delay);
    }

    /**
     * Builds error response
     */
    private PaymentResponse buildErrorResponse(String message) {
        return PaymentResponse.builder()
                .status("FAILED")
                .processorName("CyberSource")
                .responseCode("96")  // System error
                .responseMessage(message)
                .build();
    }
}
