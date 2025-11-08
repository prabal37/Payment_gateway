package com.paymentgateway.shared.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * PaymentRequest DTO - Represents a payment transaction request from merchants.
 * Used for both REST API (sync) and batch processing.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentRequest {

    @NotBlank(message = "Merchant ID is required")
    @JsonProperty("merchant_id")
    private String merchantId;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    private BigDecimal amount;

    @NotBlank(message = "Currency is required")
    @Size(min = 3, max = 3, message = "Currency must be 3-letter code")
    private String currency;

    @NotBlank(message = "Card number is required")
    @Pattern(regexp = "^[0-9]{13,19}$", message = "Invalid card number")
    @JsonProperty("card_number")
    private String cardNumber;

    @NotBlank(message = "Cardholder name is required")
    @JsonProperty("cardholder_name")
    private String cardholderName;

    @NotBlank(message = "Expiry month is required")
    @Pattern(regexp = "^(0[1-9]|1[0-2])$", message = "Invalid expiry month")
    @JsonProperty("expiry_month")
    private String expiryMonth;

    @NotBlank(message = "Expiry year is required")
    @Pattern(regexp = "^20[0-9]{2}$", message = "Invalid expiry year")
    @JsonProperty("expiry_year")
    private String expiryYear;

    @NotBlank(message = "CVV is required")
    @Pattern(regexp = "^[0-9]{3,4}$", message = "Invalid CVV")
    private String cvv;

    @NotBlank(message = "Transaction description is required")
    private String description;

    @Email(message = "Invalid email format")
    @JsonProperty("customer_email")
    private String customerEmail;

    @JsonProperty("customer_phone")
    private String customerPhone;

    @JsonProperty("order_id")
    private String orderId;

    @JsonProperty("metadata")
    private String metadata;

    @JsonProperty("processor_preference")
    private String processorPreference; // First Data, CyberSource, Stripe

    @JsonProperty("idempotency_key")
    private String idempotencyKey;
}
