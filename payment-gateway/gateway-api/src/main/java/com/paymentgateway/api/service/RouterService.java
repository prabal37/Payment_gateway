package com.paymentgateway.api.service;

import com.paymentgateway.shared.dto.PaymentRequest;
import com.paymentgateway.shared.dto.PaymentResponse;
import com.paymentgateway.shared.model.Transaction;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * RouterService - Routes transactions to appropriate formatter & connector based on processor type
 *
 * Supports:
 * - FirstData: ISO 8583 / TCP Socket (Formatter A -> Connector A)
 * - CyberSource: REST/JSON / HTTPS (Formatter B -> Connector B)
 * - Stripe: SOAP/XML or REST (Formatter C -> Connector C)
 *
 * This service maintains horizontally scalable routing logic.
 */
@Slf4j
@Service
@AllArgsConstructor
public class RouterService {

    private final FormatterService formatterService;
    private final ConnectorService connectorService;

    /**
     * Routes transaction to processor and returns response
     * @param request Payment request
     * @param transaction Transaction entity
     * @param processorName Name of processor (FirstData, CyberSource, Stripe)
     * @return Payment response from processor
     */
    public PaymentResponse routeAndProcess(PaymentRequest request, Transaction transaction,
                                          String processorName) {
        log.info("Routing transaction {} to processor: {}", transaction.getTransactionId(), processorName);

        try {
            // Format transaction according to processor requirements
            String formattedRequest = formatterService.format(request, processorName);
            log.debug("Formatted request for {}: {}", processorName, formattedRequest);

            // Send to connector for processor communication
            String processorResponse = connectorService.send(formattedRequest, processorName);
            log.debug("Processor response: {}", processorResponse);

            // Parse response and build PaymentResponse
            PaymentResponse response = connectorService.parseResponse(processorResponse, processorName);
            response.setTransactionId(transaction.getTransactionId());
            response.setMerchantId(request.getMerchantId());
            response.setCardLastFour(request.getCardNumber().substring(
                    request.getCardNumber().length() - 4));

            log.info("Transaction routed successfully. Status: {}", response.getStatus());
            return response;

        } catch (Exception e) {
            log.error("Error routing transaction to processor: {}", processorName, e);
            throw new RuntimeException("Processor routing failed", e);
        }
    }

    /**
     * Determines formatter type based on processor
     */
    public String getFormatterType(String processorName) {
        return switch (processorName.toLowerCase()) {
            case "firstdata" -> "FormatterA"; // ISO 8583
            case "cybersource" -> "FormatterB"; // REST/JSON
            case "stripe" -> "FormatterC"; // SOAP/XML
            default -> "FormatterA"; // Default to FormatterA
        };
    }

    /**
     * Determines connector type based on processor
     */
    public String getConnectorType(String processorName) {
        return switch (processorName.toLowerCase()) {
            case "firstdata" -> "ConnectorA"; // TCP Socket
            case "cybersource" -> "ConnectorB"; // HTTPS
            case "stripe" -> "ConnectorC"; // SOAP
            default -> "ConnectorA"; // Default to ConnectorA
        };
    }
}
