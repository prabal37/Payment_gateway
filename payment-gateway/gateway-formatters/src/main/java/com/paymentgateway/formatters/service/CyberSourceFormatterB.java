package com.paymentgateway.formatters.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.paymentgateway.shared.dto.PaymentRequest;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * CyberSourceFormatterB - Formats payment requests for CyberSource processor
 *
 * Output Format: JSON
 * Protocol: HTTPS REST API
 * Latency: ~5-10ms
 *
 * CyberSource API expects structured JSON with specific field mappings:
 * - clientReferenceInformation
 * - processingInformation
 * - paymentInformation
 * - orderInformation
 * - amountInformation
 */
@Slf4j
@Service
@AllArgsConstructor
public class CyberSourceFormatterB implements PaymentFormatter {

    private final ObjectMapper objectMapper;

    @Override
    public String format(PaymentRequest request) {
        log.debug("Formatting payment for CyberSource (JSON)");

        try {
            // Build CyberSource JSON structure
            Map<String, Object> payload = new LinkedHashMap<>();

            // Client Reference Information
            Map<String, String> clientRef = new HashMap<>();
            clientRef.put("code", "merchant_" + request.getMerchantId());
            clientRef.put("comments", request.getDescription());
            payload.put("clientReferenceInformation", clientRef);

            // Processing Information
            Map<String, String> processing = new HashMap<>();
            processing.put("commerceIndicator", "internet");
            processing.put("capture", "true");
            payload.put("processingInformation", processing);

            // Payment Information - Card Details
            Map<String, Object> payment = new HashMap<>();
            Map<String, String> card = new HashMap<>();
            card.put("number", request.getCardNumber());
            card.put("expirationMonth", request.getExpiryMonth());
            card.put("expirationYear", request.getExpiryYear());
            card.put("securityCode", request.getCvv());
            payment.put("card", card);
            payload.put("paymentInformation", payment);

            // Order Information - Billing Details
            Map<String, Object> order = new HashMap<>();
            Map<String, Object> billTo = new HashMap<>();
            String[] nameParts = request.getCardholderName().split(" ", 2);
            billTo.put("firstName", nameParts[0]);
            billTo.put("lastName", nameParts.length > 1 ? nameParts[1] : nameParts[0]);
            billTo.put("email", request.getCustomerEmail());
            order.put("billTo", billTo);

            Map<String, Object> lineItems = new HashMap<>();
            lineItems.put("description", request.getDescription());
            lineItems.put("unitPrice", request.getAmount().toString());
            order.put("lineItems", lineItems);
            payload.put("orderInformation", order);

            // Amount Information
            Map<String, String> amount = new HashMap<>();
            amount.put("currency", request.getCurrency());
            amount.put("totalAmount", request.getAmount().toString());
            payload.put("amountInformation", amount);

            String json = objectMapper.writeValueAsString(payload);
            log.debug("CyberSource JSON payload created: {} bytes", json.length());

            return json;

        } catch (Exception e) {
            log.error("Error formatting CyberSource request", e);
            throw new RuntimeException("Failed to format CyberSource request", e);
        }
    }

    @Override
    public String getFormatterType() {
        return "B";
    }

    @Override
    public String getProcessorName() {
        return "CyberSource";
    }
}
