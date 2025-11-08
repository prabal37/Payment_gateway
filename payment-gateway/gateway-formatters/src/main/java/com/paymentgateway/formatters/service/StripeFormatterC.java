package com.paymentgateway.formatters.service;

import com.paymentgateway.shared.dto.PaymentRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * StripeFormatterC - Formats payment requests for Stripe processor
 *
 * Output Format: SOAP/XML
 * Protocol: HTTPS SOAP
 * Latency: ~5-10ms
 *
 * Stripe SOAP expects XML envelope format with ChargeRequest message type
 * This is a simplified SOAP representation suitable for Stripe integration
 */
@Slf4j
@Service
public class StripeFormatterC implements PaymentFormatter {

    @Override
    public String format(PaymentRequest request) {
        log.debug("Formatting payment for Stripe (SOAP/XML)");

        // Build SOAP/XML envelope
        StringBuilder xml = new StringBuilder();

        // XML Declaration
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");

        // SOAP Envelope
        xml.append("<soap:Envelope\n");
        xml.append("  xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"\n");
        xml.append("  xmlns:tns=\"https://api.stripe.com/stripe-api\">\n");
        xml.append("  <soap:Body>\n");
        xml.append("    <tns:ChargeRequest>\n");

        // Merchant Information
        xml.append("      <MerchantID>").append(escapeXml(request.getMerchantId())).append("</MerchantID>\n");
        xml.append("      <ApiKey>").append("sk_live_xxxxxxxxxxxxx").append("</ApiKey>\n");

        // Transaction Amount
        xml.append("      <Amount>").append(request.getAmount()).append("</Amount>\n");
        xml.append("      <Currency>").append(request.getCurrency()).append("</Currency>\n");

        // Card Details
        xml.append("      <CardDetails>\n");
        xml.append("        <CardNumber>").append(escapeXml(request.getCardNumber())).append("</CardNumber>\n");
        xml.append("        <CardholderName>").append(escapeXml(request.getCardholderName())).append("</CardholderName>\n");
        xml.append("        <ExpiryMonth>").append(request.getExpiryMonth()).append("</ExpiryMonth>\n");
        xml.append("        <ExpiryYear>").append(request.getExpiryYear()).append("</ExpiryYear>\n");
        xml.append("        <CVV>").append(escapeXml(request.getCvv())).append("</CVV>\n");
        xml.append("      </CardDetails>\n");

        // Billing Information
        xml.append("      <BillingDetails>\n");
        xml.append("        <Email>").append(escapeXml(request.getCustomerEmail())).append("</Email>\n");
        xml.append("        <Description>").append(escapeXml(request.getDescription())).append("</Description>\n");
        xml.append("      </BillingDetails>\n");

        // Idempotency (for retry safety)
        xml.append("      <IdempotencyKey>").append(request.getIdempotencyKey()).append("</IdempotencyKey>\n");

        xml.append("    </tns:ChargeRequest>\n");
        xml.append("  </soap:Body>\n");
        xml.append("</soap:Envelope>");

        log.debug("SOAP/XML envelope constructed: {} bytes", xml.length());

        return xml.toString();
    }

    @Override
    public String getFormatterType() {
        return "C";
    }

    @Override
    public String getProcessorName() {
        return "Stripe";
    }

    /**
     * Escapes XML special characters to prevent injection
     */
    private String escapeXml(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("&", "&amp;")
                   .replaceAll("<", "&lt;")
                   .replaceAll(">", "&gt;")
                   .replaceAll("\"", "&quot;")
                   .replaceAll("'", "&apos;");
    }
}
