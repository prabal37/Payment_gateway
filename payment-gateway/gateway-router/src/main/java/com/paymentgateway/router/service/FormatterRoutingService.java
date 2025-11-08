package com.paymentgateway.router.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.paymentgateway.shared.dto.PaymentRequest;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * FormatterRoutingService - Routes requests to appropriate payment formatter
 *
 * Formatters convert standardized PaymentRequest into processor-specific formats:
 * - Formatter A: ISO 8583 format for FirstData (TCP Socket)
 * - Formatter B: JSON format for CyberSource (REST/HTTPS)
 * - Formatter C: XML format for Stripe (SOAP)
 */
@Slf4j
@Service
@AllArgsConstructor
public class FormatterRoutingService {

    private final ObjectMapper objectMapper;

    /**
     * Routes payment request to appropriate formatter based on processor type
     *
     * @param request PaymentRequest to format
     * @param processorName Target processor (FirstData, CyberSource, Stripe)
     * @return Formatted request as String
     */
    public String formatRequest(PaymentRequest request, String processorName) {
        log.debug("Formatting request for processor: {}", processorName);

        try {
            return switch (processorName.toLowerCase()) {
                case "firstdata" -> formatForFirstData(request);
                case "cybersource" -> formatForCyberSource(request);
                case "stripe" -> formatForStripe(request);
                default -> throw new IllegalArgumentException("Unknown processor: " + processorName);
            };
        } catch (Exception e) {
            log.error("Error formatting request", e);
            return null;
        }
    }

    /**
     * Formats request for FirstData processor (ISO 8583 format)
     * Simplified ISO 8583 request structure
     *
     * @param request PaymentRequest
     * @return ISO 8583 formatted message as String
     */
    private String formatForFirstData(PaymentRequest request) {
        log.debug("Formatting request for FirstData (ISO 8583)");

        // Simplified ISO 8583 message structure
        StringBuilder iso8583 = new StringBuilder();

        // MTI (Message Type Indicator)
        iso8583.append("0x0200");  // Financial request/reply

        // PAN (Primary Account Number)
        iso8583.append("|").append(request.getCardNumber());

        // Amount
        iso8583.append("|").append(String.format("%012d", request.getAmount().longValue()));

        // Card expiry
        iso8583.append("|").append(request.getExpiryMonth())
               .append(request.getExpiryYear());

        // CVV
        iso8583.append("|").append(request.getCvv());

        // Cardholder name
        iso8583.append("|").append(request.getCardholderName());

        // Merchant ID
        iso8583.append("|").append(request.getMerchantId());

        // Currency code
        iso8583.append("|").append(request.getCurrency());

        return iso8583.toString();
    }

    /**
     * Formats request for CyberSource processor (JSON REST format)
     *
     * @param request PaymentRequest
     * @return JSON formatted request as String
     */
    private String formatForCyberSource(PaymentRequest request) {
        log.debug("Formatting request for CyberSource (JSON/REST)");

        try {
            // Build JSON structure for CyberSource
            String json = objectMapper.writeValueAsString(new Object() {
                public final String clientReferenceInformation_code = "merchant_" + request.getMerchantId();
                public final Object processingInformation = new Object() {
                    public final String commerceIndicator = "internet";
                };
                public final Object orderInformation = new Object() {
                    public final Object billTo = new Object() {
                        public final String firstName = request.getCardholderName().split(" ")[0];
                        public final String lastName = request.getCardholderName().contains(" ") ?
                                request.getCardholderName().substring(request.getCardholderName().lastIndexOf(" ") + 1) :
                                request.getCardholderName();
                        public final String email = request.getCustomerEmail();
                    };
                };
                public final Object paymentInformation = new Object() {
                    public final Object card = new Object() {
                        public final String number = request.getCardNumber();
                        public final String expirationMonth = request.getExpiryMonth();
                        public final String expirationYear = request.getExpiryYear();
                        public final String securityCode = request.getCvv();
                    };
                };
                public final Object amountInformation = new Object() {
                    public final String currency = request.getCurrency();
                    public final String totalAmount = request.getAmount().toString();
                };
            });

            return json;
        } catch (Exception e) {
            log.error("Error formatting CyberSource request", e);
            return null;
        }
    }

    /**
     * Formats request for Stripe processor (SOAP/XML format)
     *
     * @param request PaymentRequest
     * @return XML formatted request as String
     */
    private String formatForStripe(PaymentRequest request) {
        log.debug("Formatting request for Stripe (SOAP/XML)");

        // Build XML SOAP envelope for Stripe
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\">\n");
        xml.append("  <soap:Body>\n");
        xml.append("    <ChargeRequest>\n");

        xml.append("      <MerchantID>").append(escapeSqlInjection(request.getMerchantId())).append("</MerchantID>\n");
        xml.append("      <Amount>").append(request.getAmount()).append("</Amount>\n");
        xml.append("      <Currency>").append(request.getCurrency()).append("</Currency>\n");

        xml.append("      <CardDetails>\n");
        xml.append("        <CardNumber>").append(escapeSqlInjection(request.getCardNumber())).append("</CardNumber>\n");
        xml.append("        <CardholderName>").append(escapeSqlInjection(request.getCardholderName())).append("</CardholderName>\n");
        xml.append("        <ExpiryMonth>").append(request.getExpiryMonth()).append("</ExpiryMonth>\n");
        xml.append("        <ExpiryYear>").append(request.getExpiryYear()).append("</ExpiryYear>\n");
        xml.append("        <CVV>").append(request.getCvv()).append("</CVV>\n");
        xml.append("      </CardDetails>\n");

        xml.append("      <Description>").append(escapeSqlInjection(request.getDescription())).append("</Description>\n");
        xml.append("      <CustomerEmail>").append(escapeSqlInjection(request.getCustomerEmail())).append("</CustomerEmail>\n");

        xml.append("    </ChargeRequest>\n");
        xml.append("  </soap:Body>\n");
        xml.append("</soap:Envelope>");

        return xml.toString();
    }

    /**
     * Simple XML escape for user input to prevent injection
     */
    private String escapeSqlInjection(String input) {
        if (input == null) {
            return "";
        }
        return input.replaceAll("&", "&amp;")
                   .replaceAll("<", "&lt;")
                   .replaceAll(">", "&gt;")
                   .replaceAll("\"", "&quot;")
                   .replaceAll("'", "&apos;");
    }
}
