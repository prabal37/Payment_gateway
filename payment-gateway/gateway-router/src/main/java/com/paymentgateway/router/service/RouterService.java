package com.paymentgateway.router.service;

import com.paymentgateway.shared.dto.PaymentRequest;
import com.paymentgateway.shared.dto.PaymentResponse;
import com.paymentgateway.shared.service.MerchantSORService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * RouterService - Routes payment transactions to appropriate formatters and connectors
 *
 * Architecture:
 * - Handles both synchronous (REST API) and asynchronous (Batch) transaction routing
 * - Balances load across formatter & connector pools
 * - Supports 3 payment processors: FirstData (ISO 8583), CyberSource (REST/JSON), Stripe (SOAP/XML)
 *
 * Routing Logic:
 * 1. Get merchant's preferred processor from SOR
 * 2. Determine appropriate formatter type (A, B, or C)
 * 3. Invoke corresponding connector
 * 4. Return formatted response
 */
@Slf4j
@Service
@AllArgsConstructor
public class RouterService {

    private final MerchantSORService merchantSORService;
    private final FormatterRoutingService formatterRoutingService;
    private final ConnectorRoutingService connectorRoutingService;

    /**
     * Routes a transaction to the appropriate processor
     * Used by both synchronous (REST API) and asynchronous (Batch Processor) paths
     *
     * @param request PaymentRequest containing transaction details
     * @param merchantId Merchant ID for processor preference lookup
     * @param isAsync true for batch processing, false for real-time
     * @return PaymentResponse with processor result
     */
    public PaymentResponse routeAndProcess(PaymentRequest request, String merchantId, boolean isAsync) {
        log.info("Routing transaction. Merchant: {}, Amount: {}, Async: {}",
                merchantId, request.getAmount(), isAsync);

        try {
            // 1. Determine processor preference
            String processorName = determineProcessor(request, merchantId);
            log.debug("Transaction routed to processor: {}", processorName);

            // 2. Get formatter for processor
            String formattedRequest = formatterRoutingService.formatRequest(request, processorName);
            if (formattedRequest == null) {
                throw new RuntimeException("Failed to format request for processor: " + processorName);
            }

            // 3. Send to processor via connector
            PaymentResponse response = connectorRoutingService.sendToProcessor(
                    formattedRequest, processorName, request);

            if (response == null) {
                throw new RuntimeException("No response from processor: " + processorName);
            }

            response.setProcessorName(processorName);
            log.info("Transaction routed successfully. Status: {}", response.getStatus());

            return response;

        } catch (Exception e) {
            log.error("Error routing transaction", e);
            return PaymentResponse.builder()
                    .status("FAILED")
                    .responseMessage("Routing error: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Routes transaction using only request's processor preference
     * Simpler routing without SOR lookup
     *
     * @param request PaymentRequest with processorPreference field
     * @param isAsync true for batch processing, false for real-time
     * @return PaymentResponse with processor result
     */
    public PaymentResponse routeWithPreference(PaymentRequest request, boolean isAsync) {
        String processorName = request.getProcessorPreference() != null ?
                request.getProcessorPreference() : "FirstData";
        return routeAndProcess(request, request.getMerchantId(), isAsync);
    }

    /**
     * Determines which processor to use based on merchant SOR and request preference
     *
     * Priority:
     * 1. Merchant's configured preferred processor (from SOR)
     * 2. Request's processor preference (if merchant not found)
     * 3. Default: FirstData
     *
     * @param request PaymentRequest
     * @param merchantId Merchant ID
     * @return Processor name (FirstData, CyberSource, or Stripe)
     */
    private String determineProcessor(PaymentRequest request, String merchantId) {
        try {
            // Get merchant's preferred processor from SOR
            String preferredProcessor = merchantSORService.getPreferredProcessor(merchantId);
            if (preferredProcessor != null) {
                validateProcessor(preferredProcessor);
                return preferredProcessor;
            }
        } catch (Exception e) {
            log.warn("Could not get merchant preferred processor: {}", e.getMessage());
        }

        // Fall back to request preference
        if (request.getProcessorPreference() != null) {
            validateProcessor(request.getProcessorPreference());
            return request.getProcessorPreference();
        }

        // Default processor
        return "FirstData";
    }

    /**
     * Validates processor name
     */
    private void validateProcessor(String processorName) {
        if (!processorName.equalsIgnoreCase("FirstData") &&
            !processorName.equalsIgnoreCase("CyberSource") &&
            !processorName.equalsIgnoreCase("Stripe")) {
            throw new IllegalArgumentException("Invalid processor: " + processorName);
        }
    }

    /**
     * Gets formatter type based on processor
     *
     * @param processorName Processor name
     * @return Formatter type (A, B, or C)
     */
    public String getFormatterType(String processorName) {
        return switch (processorName.toLowerCase()) {
            case "firstdata" -> "A";          // ISO 8583 / TCP Socket
            case "cybersource" -> "B";        // REST / JSON / HTTPS
            case "stripe" -> "C";             // SOAP / XML
            default -> throw new IllegalArgumentException("Unknown processor: " + processorName);
        };
    }

    /**
     * Gets connector type based on processor
     *
     * @param processorName Processor name
     * @return Connector type (A, B, or C)
     */
    public String getConnectorType(String processorName) {
        return switch (processorName.toLowerCase()) {
            case "firstdata" -> "A";          // TCP Socket
            case "cybersource" -> "B";        // HTTPS
            case "stripe" -> "C";             // SOAP
            default -> throw new IllegalArgumentException("Unknown processor: " + processorName);
        };
    }
}
