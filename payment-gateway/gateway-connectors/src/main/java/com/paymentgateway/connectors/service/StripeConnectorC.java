package com.paymentgateway.connectors.service;

import com.paymentgateway.shared.dto.PaymentResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Random;

/**
 * StripeConnectorC - Communicates with Stripe payment processor
 *
 * Protocol: SOAP/XML over HTTPS
 * Endpoint: https://api.stripe.com/v1
 * Authentication: API key based
 * Latency: ~100-200ms
 *
 * This implementation simulates the actual SOAP/XML calls.
 * In production, use a SOAP client library (e.g., Apache CXF, JAX-WS).
 */
@Slf4j
@Service
public class StripeConnectorC implements PaymentConnector {

    @Value("${payment-gateway.processors.stripe.api-key:sk_test_xxxxx}")
    private String apiKey;

    @Value("${payment-gateway.processors.stripe.endpoint:https://api.stripe.com}")
    private String endpoint;

    @Value("${payment-gateway.processors.stripe.timeout-ms:30000}")
    private long timeoutMs;

    private static final Random random = new Random();

    @Override
    public PaymentResponse send(String formattedRequest) {
        log.info("Sending SOAP/XML request to Stripe at {}", endpoint);

        try {
            // Parse SOAP/XML request
            // In production: use SOAP client library to parse and validate

            // Simulate HTTPS SOAP call
            // POST to /v1/charges with API key in headers
            simulateNetworkDelay(100, 200);

            // Simulate Stripe response
            PaymentResponse response = simulateStripeResponse(formattedRequest);

            log.info("Stripe response received: {}", response.getStatus());
            return response;

        } catch (Exception e) {
            log.error("Stripe connector error", e);
            return buildErrorResponse("Stripe connection failed: " + e.getMessage());
        }
    }

    @Override
    public String getConnectorType() {
        return "C";
    }

    @Override
    public String getProcessorName() {
        return "Stripe";
    }

    @Override
    public boolean isAvailable() {
        log.debug("Checking Stripe availability");
        try {
            // In production: implement actual health check
            // HEAD /v1/charges with API key
            // For now, simulate as always available
            return true;
        } catch (Exception e) {
            log.warn("Stripe unavailable: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Simulates Stripe SOAP/XML response
     */
    private PaymentResponse simulateStripeResponse(String soapRequest) {
        try {
            // Parse SOAP/XML request (simplified)
            // Look for Amount field in XML
            boolean isHighAmount = soapRequest.contains("<Amount>8000</Amount>") ||
                                  soapRequest.contains("<Amount>9000</Amount>") ||
                                  soapRequest.contains("<Amount>10000</Amount>");

            // Simulate decline for high amounts
            if (isHighAmount) {
                return PaymentResponse.builder()
                        .status("DECLINED")
                        .processorName("Stripe")
                        .processorReference("STRIPE-" + System.nanoTime())
                        .responseCode("card_declined")
                        .responseMessage("Your card was declined")
                        .build();
            }

            // Otherwise approve
            return PaymentResponse.builder()
                    .status("APPROVED")
                    .processorName("Stripe")
                    .processorReference("STRIPE-" + System.nanoTime())
                    .authCode(String.format("%06d", random.nextInt(1000000)))
                    .responseCode("succeeded")
                    .responseMessage("Payment succeeded")
                    .processedAt(LocalDateTime.now())
                    .build();

        } catch (Exception e) {
            log.error("Error parsing Stripe response", e);
            return buildErrorResponse("Failed to parse Stripe response");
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
                .processorName("Stripe")
                .responseCode("api_error")
                .responseMessage(message)
                .build();
    }
}
