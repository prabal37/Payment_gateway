package com.paymentgateway.formatters.service;

import com.paymentgateway.shared.dto.PaymentRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * FirstDataFormatterA - Formats payment requests for FirstData processor
 *
 * Output Format: ISO 8583 (binary)
 * Protocol: TCP Socket (port 9000-9002)
 * Latency: ~5-10ms
 *
 * ISO 8583 Structure:
 * - MTI (Message Type Indicator): 4 bytes
 * - Bitmap: 8 bytes (indicates which fields are present)
 * - Fields: Variable length, delimited by bitmap
 *
 * Simplified format for demonstration:
 * MTI|PAN|Amount|Expiry|CVV|Cardholder|MerchantID|Currency
 */
@Slf4j
@Service
public class FirstDataFormatterA implements PaymentFormatter {

    @Override
    public String format(PaymentRequest request) {
        log.debug("Formatting payment for FirstData (ISO 8583)");

        // Build ISO 8583 message
        StringBuilder iso8583 = new StringBuilder();

        // 1. MTI (Message Type Indicator)
        iso8583.append("0x0200");  // Financial request/reply

        // 2. PAN (Primary Account Number) - Field 2
        iso8583.append("|").append(request.getCardNumber());

        // 3. Amount (Field 4) - Zero-padded to 12 digits
        iso8583.append("|").append(String.format("%012d", request.getAmount().longValue()));

        // 4. Card Expiry (Field 14) - MMYY format
        iso8583.append("|").append(request.getExpiryMonth()).append(request.getExpiryYear());

        // 5. CVV (Field 52) - Service Code
        iso8583.append("|").append(request.getCvv());

        // 6. Cardholder Name (Field 45)
        iso8583.append("|").append(escapeFieldValue(request.getCardholderName()));

        // 7. Merchant ID (Field 41)
        iso8583.append("|").append(request.getMerchantId());

        // 8. Currency Code (Field 49) - ISO 4217
        iso8583.append("|").append(request.getCurrency());

        log.debug("ISO 8583 message constructed: {} bytes", iso8583.length());

        return iso8583.toString();
    }

    @Override
    public String getFormatterType() {
        return "A";
    }

    @Override
    public String getProcessorName() {
        return "FirstData";
    }

    /**
     * Escapes field values to prevent ISO 8583 parsing issues
     */
    private String escapeFieldValue(String value) {
        if (value == null) {
            return "";
        }
        // Remove pipes and special characters
        return value.replaceAll("\\|", "").replaceAll("[^a-zA-Z0-9 ]", "");
    }
}
