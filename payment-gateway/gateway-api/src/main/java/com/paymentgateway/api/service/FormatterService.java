package com.paymentgateway.api.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.paymentgateway.shared.dto.PaymentRequest;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * FormatterService - Formats payment requests for different processors
 *
 * Supports:
 * - Formatter A: ISO 8583 (FirstData)
 * - Formatter B: REST/JSON (CyberSource)
 * - Formatter C: SOAP/XML (Stripe)
 */
@Slf4j
@Service
@AllArgsConstructor
public class FormatterService {

    private final ObjectMapper objectMapper;
    private final XmlMapper xmlMapper;

    /**
     * Formats payment request for specified processor
     */
    public String format(PaymentRequest request, String processorName) {
        try {
            return switch (processorName.toLowerCase()) {
                case "firstdata" -> formatForFirstData(request);
                case "cybersource" -> formatForCyberSource(request);
                case "stripe" -> formatForStripe(request);
                default -> formatForFirstData(request);
            };
        } catch (Exception e) {
            log.error("Error formatting request for processor: {}", processorName, e);
            throw new RuntimeException("Formatting failed", e);
        }
    }

    /**
     * Formatter A - ISO 8583 format for FirstData
     * ISO 8583 is a banking standard for financial transaction messaging
     */
    private String formatForFirstData(PaymentRequest request) throws Exception {
        Map<String, Object> iso8583 = new HashMap<>();

        // ISO 8583 Message Type Indicator (MTI): 0200 = Financial request
        iso8583.put("MTI", "0200");

        // Primary Bitmap (indicates which fields are present)
        iso8583.put("bitmap", "B240000000000000001084C00000000");

        // Field 2: Primary Account Number (PAN)
        iso8583.put("field_2_pan", request.getCardNumber());

        // Field 3: Processing Code (000000 = purchase)
        iso8583.put("field_3_processing_code", "000000");

        // Field 4: Transaction Amount (12 digits, no decimal)
        iso8583.put("field_4_amount", String.format("%012d", request.getAmount().longValue() * 100));

        // Field 12: Time (HHMMSS)
        iso8583.put("field_12_time", String.format("%06d", System.currentTimeMillis() % 1000000));

        // Field 13: Date (MMDD)
        java.time.LocalDate now = java.time.LocalDate.now();
        iso8583.put("field_13_date", String.format("%02d%02d", now.getMonthValue(), now.getDayOfMonth()));

        // Field 14: Expiry Date (YYMM)
        iso8583.put("field_14_expiry", request.getExpiryYear().substring(2) + request.getExpiryMonth());

        // Field 35: Track 2 Data
        iso8583.put("field_35_track2", formatTrack2(request));

        // Field 52: PIN Block
        iso8583.put("field_52_pin", "0000000000000000");

        // Field 55: ICC Data
        iso8583.put("field_55_icc", "9500050000000000");

        log.debug("ISO 8583 formatted request");
        return objectMapper.writeValueAsString(iso8583);
    }

    /**
     * Formatter B - REST/JSON format for CyberSource
     */
    private String formatForCyberSource(PaymentRequest request) throws Exception {
        Map<String, Object> cybersource = new HashMap<>();

        Map<String, Object> processingInfo = new HashMap<>();
        processingInfo.put("capture", false);
        cybersource.put("processingInformation", processingInfo);

        Map<String, Object> orderInfo = new HashMap<>();
        orderInfo.put("orderNumber", request.getOrderId() != null ? request.getOrderId() : System.currentTimeMillis());
        cybersource.put("orderInformation", orderInfo);

        Map<String, Object> paymentInfo = new HashMap<>();
        Map<String, Object> cardData = new HashMap<>();
        cardData.put("number", request.getCardNumber());
        cardData.put("expirationMonth", request.getExpiryMonth());
        cardData.put("expirationYear", request.getExpiryYear());
        cardData.put("securityCode", request.getCvv());
        paymentInfo.put("card", cardData);
        cybersource.put("paymentInformation", paymentInfo);

        Map<String, Object> amountInfo = new HashMap<>();
        amountInfo.put("totalAmount", request.getAmount().toString());
        amountInfo.put("currency", request.getCurrency());
        cybersource.put("amountInformation", amountInfo);

        log.debug("CyberSource JSON formatted request");
        return objectMapper.writeValueAsString(cybersource);
    }

    /**
     * Formatter C - SOAP/XML format for Stripe
     */
    private String formatForStripe(PaymentRequest request) throws Exception {
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        xml.append("<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\">");
        xml.append("<soap:Body>");
        xml.append("<ChargeRequest xmlns=\"http://stripe.api/\">");

        xml.append("<amount>").append(request.getAmount().longValue() * 100).append("</amount>");
        xml.append("<currency>").append(request.getCurrency()).append("</currency>");
        xml.append("<source>");
        xml.append("<card_number>").append(request.getCardNumber()).append("</card_number>");
        xml.append("<exp_month>").append(request.getExpiryMonth()).append("</exp_month>");
        xml.append("<exp_year>").append(request.getExpiryYear()).append("</exp_year>");
        xml.append("<cvc>").append(request.getCvv()).append("</cvc>");
        xml.append("</source>");
        xml.append("<description>").append(request.getDescription()).append("</description>");

        xml.append("</ChargeRequest>");
        xml.append("</soap:Body>");
        xml.append("</soap:Envelope>");

        log.debug("Stripe SOAP/XML formatted request");
        return xml.toString();
    }

    /**
     * Formats Track 2 data for ISO 8583
     */
    private String formatTrack2(PaymentRequest request) {
        return request.getCardNumber() + "=" +
               request.getExpiryYear().substring(2) +
               request.getExpiryMonth();
    }
}
