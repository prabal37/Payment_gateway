package com.paymentgateway.connectors.service;

import com.paymentgateway.shared.dto.PaymentResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Random;

/**
 * FirstDataConnectorA - Communicates with FirstData payment processor
 *
 * Protocol: ISO 8583 over TCP Socket
 * Host: fd.example.com (configurable)
 * Port: 9000-9002 (configurable)
 * Latency: ~200-300ms
 *
 * This implementation simulates the actual TCP connection.
 * In production, replace with actual socket communication library.
 */
@Slf4j
@Service
public class FirstDataConnectorA implements PaymentConnector {

    @Value("${payment-gateway.processors.firstdata.host:fd.example.com}")
    private String host;

    @Value("${payment-gateway.processors.firstdata.port:9000}")
    private int port;

    @Value("${payment-gateway.processors.firstdata.timeout-ms:30000}")
    private long timeoutMs;

    private static final Random random = new Random();

    @Override
    public PaymentResponse send(String formattedRequest) {
        log.info("Sending ISO 8583 request to FirstData at {}:{}", host, port);

        try {
            // Simulate TCP socket connection and communication
            // In production: use Socket or NIO for actual TCP communication
            simulateNetworkDelay(200, 300);

            // Simulate response from FirstData
            PaymentResponse response = simulateFirstDataResponse(formattedRequest);

            log.info("FirstData response received: {}", response.getStatus());
            return response;

        } catch (Exception e) {
            log.error("FirstData connector error", e);
            return buildErrorResponse("FirstData connection failed: " + e.getMessage());
        }
    }

    @Override
    public String getConnectorType() {
        return "A";
    }

    @Override
    public String getProcessorName() {
        return "FirstData";
    }

    @Override
    public boolean isAvailable() {
        log.debug("Checking FirstData availability at {}:{}", host, port);
        try {
            // In production: implement actual health check
            // For now, simulate as always available
            return true;
        } catch (Exception e) {
            log.warn("FirstData unavailable: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Simulates FirstData response based on ISO 8583 message
     */
    private PaymentResponse simulateFirstDataResponse(String isoMessage) {
        // Parse ISO 8583 request (simplified)
        boolean isHighAmount = isoMessage.contains("999999999999");

        // Simulate decline for high amounts
        if (isHighAmount) {
            return PaymentResponse.builder()
                    .status("DECLINED")
                    .processorName("FirstData")
                    .processorReference("FD-" + System.nanoTime())
                    .responseCode("05")  // Generic decline
                    .responseMessage("Declined")
                    .build();
        }

        // Otherwise approve
        return PaymentResponse.builder()
                .status("APPROVED")
                .processorName("FirstData")
                .processorReference("FD-" + System.nanoTime())
                .authCode(String.format("%06d", random.nextInt(1000000)))
                .responseCode("00")  // Approved
                .responseMessage("Approved")
                .processedAt(LocalDateTime.now())
                .build();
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
                .processorName("FirstData")
                .responseCode("96")  // System error
                .responseMessage(message)
                .build();
    }
}
