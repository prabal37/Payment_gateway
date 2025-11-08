package com.paymentgateway.api.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.paymentgateway.shared.dto.PaymentResponse;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * ConnectorService - Communicates with payment processors
 *
 * Supports:
 * - Connector A: TCP Socket (FirstData) - ISO 8583
 * - Connector B: HTTPS/REST (CyberSource)
 * - Connector C: SOAP (Stripe)
 *
 * In production, these would connect to actual processor endpoints with proper
 * SSL/TLS certificates, authentication, and error handling.
 */
@Slf4j
@Service
@AllArgsConstructor
public class ConnectorService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    /**
     * Sends formatted request to processor
     */
    public String send(String formattedRequest, String processorName) {
        try {
            return switch (processorName.toLowerCase()) {
                case "firstdata" -> sendToFirstData(formattedRequest);
                case "cybersource" -> sendToCyberSource(formattedRequest);
                case "stripe" -> sendToStripe(formattedRequest);
                default -> sendToFirstData(formattedRequest);
            };
        } catch (Exception e) {
            log.error("Error sending to processor: {}", processorName, e);
            throw new RuntimeException("Connector send failed", e);
        }
    }

    /**
     * Connector A - TCP Socket to FirstData (ISO 8583)
     * In production: implement ISO 8583 socket communication with proper
     * connection pooling, timeout handling, and SSL/TLS
     */
    private String sendToFirstData(String formattedRequest) {
        log.info("Sending ISO 8583 request to FirstData");

        // Simulated FirstData response
        try {
            Map<String, Object> response = new HashMap<>();
            response.put("responseCode", "00"); // Approved
            response.put("responseMessage", "APPROVED");
            response.put("authCode", String.format("%06d", System.currentTimeMillis() % 1000000));
            response.put("terminalId", "TERM001");
            response.put("merchantId", "MERCHANT001");
            response.put("processorReference", "FD-" + System.nanoTime());

            return objectMapper.writeValueAsString(response);
        } catch (Exception e) {
            log.error("Error in FirstData connector", e);
            throw new RuntimeException("FirstData connector failed", e);
        }
    }

    /**
     * Connector B - HTTPS to CyberSource (REST/JSON)
     */
    private String sendToCyberSource(String formattedRequest) {
        log.info("Sending REST/JSON request to CyberSource");

        // Simulated CyberSource response
        try {
            Map<String, Object> response = new HashMap<>();
            response.put("id", "CS-" + System.nanoTime());
            response.put("status", "AUTHORIZED");
            response.put("processingInformation", Map.of("status", "APPROVED"));
            response.put("riskInformation", Map.of("score", "10"));
            response.put("authorizationInformation", Map.of("authCode", String.format("%08d", System.nanoTime() % 100000000)));

            return objectMapper.writeValueAsString(response);
        } catch (Exception e) {
            log.error("Error in CyberSource connector", e);
            throw new RuntimeException("CyberSource connector failed", e);
        }
    }

    /**
     * Connector C - SOAP to Stripe
     */
    private String sendToStripe(String formattedRequest) {
        log.info("Sending SOAP request to Stripe");

        // Simulated Stripe response
        StringBuilder soapResponse = new StringBuilder();
        soapResponse.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        soapResponse.append("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\">");
        soapResponse.append("<soap:Body>");
        soapResponse.append("<ChargeResponse xmlns=\"http://stripe.api/\">");
        soapResponse.append("<id>ch_").append(System.nanoTime()).append("</id>");
        soapResponse.append("<status>succeeded</status>");
        soapResponse.append("<amount>").append(System.currentTimeMillis() % 10000).append("</amount>");
        soapResponse.append("<currency>USD</currency>");
        soapResponse.append("<authCode>").append(String.format("%06d", System.currentTimeMillis() % 1000000)).append("</authCode>");
        soapResponse.append("</ChargeResponse>");
        soapResponse.append("</soap:Body>");
        soapResponse.append("</soap:Envelope>");

        return soapResponse.toString();
    }

    /**
     * Parses processor response and builds PaymentResponse
     */
    public PaymentResponse parseResponse(String processorResponse, String processorName) {
        try {
            return switch (processorName.toLowerCase()) {
                case "firstdata" -> parseFirstDataResponse(processorResponse);
                case "cybersource" -> parseCyberSourceResponse(processorResponse);
                case "stripe" -> parseStripeResponse(processorResponse);
                default -> parseFirstDataResponse(processorResponse);
            };
        } catch (Exception e) {
            log.error("Error parsing response from processor: {}", processorName, e);
            throw new RuntimeException("Response parsing failed", e);
        }
    }

    /**
     * Parses FirstData ISO 8583 response
     */
    private PaymentResponse parseFirstDataResponse(String response) throws Exception {
        Map<String, Object> respMap = objectMapper.readValue(response, Map.class);

        String responseCode = (String) respMap.get("responseCode");
        boolean isApproved = "00".equals(responseCode) || "000".equals(responseCode);

        return PaymentResponse.builder()
                .processorName("FirstData")
                .processorReference((String) respMap.get("processorReference"))
                .authCode((String) respMap.get("authCode"))
                .responseCode(responseCode)
                .responseMessage((String) respMap.get("responseMessage"))
                .status(isApproved ? "APPROVED" : "DECLINED")
                .processedAt(LocalDateTime.now())
                .build();
    }

    /**
     * Parses CyberSource REST response
     */
    private PaymentResponse parseCyberSourceResponse(String response) throws Exception {
        Map<String, Object> respMap = objectMapper.readValue(response, Map.class);

        Map<String, Object> processingInfo = (Map<String, Object>) respMap.get("processingInformation");
        String status = (String) processingInfo.get("status");
        boolean isApproved = "APPROVED".equalsIgnoreCase(status) || "AUTHORIZED".equalsIgnoreCase(status);

        Map<String, Object> authInfo = (Map<String, Object>) respMap.get("authorizationInformation");

        return PaymentResponse.builder()
                .processorName("CyberSource")
                .processorReference((String) respMap.get("id"))
                .authCode((String) (authInfo != null ? authInfo.get("authCode") : "N/A"))
                .responseCode("00")
                .responseMessage(status)
                .status(isApproved ? "APPROVED" : "DECLINED")
                .processedAt(LocalDateTime.now())
                .build();
    }

    /**
     * Parses Stripe SOAP response
     */
    private PaymentResponse parseStripeResponse(String response) {
        // Simple XML parsing for SOAP response
        boolean isSucceeded = response.contains("<status>succeeded</status>");
        String transactionId = extractXmlValue(response, "id");
        String authCode = extractXmlValue(response, "authCode");

        return PaymentResponse.builder()
                .processorName("Stripe")
                .processorReference(transactionId)
                .authCode(authCode)
                .responseCode("00")
                .responseMessage(isSucceeded ? "APPROVED" : "DECLINED")
                .status(isSucceeded ? "APPROVED" : "DECLINED")
                .processedAt(LocalDateTime.now())
                .build();
    }

    /**
     * Extracts value from XML response
     */
    private String extractXmlValue(String xml, String tag) {
        String openTag = "<" + tag + ">";
        String closeTag = "</" + tag + ">";

        int startIndex = xml.indexOf(openTag);
        int endIndex = xml.indexOf(closeTag);

        if (startIndex != -1 && endIndex != -1) {
            return xml.substring(startIndex + openTag.length(), endIndex);
        }

        return "N/A";
    }
}
