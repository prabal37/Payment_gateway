package com.paymentgateway.shared.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * PaymentResponse DTO - Response returned to merchants after transaction processing.
 * Contains transaction status, processor response, and authorization details.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentResponse {

    @JsonProperty("transaction_id")
    private String transactionId;

    @JsonProperty("merchant_id")
    private String merchantId;

    private BigDecimal amount;

    private String currency;

    private String status; // APPROVED, DECLINED, FAILED, ERROR

    @JsonProperty("processor_name")
    private String processorName;

    @JsonProperty("processor_reference")
    private String processorReference;

    @JsonProperty("auth_code")
    private String authCode;

    @JsonProperty("response_code")
    private String responseCode;

    @JsonProperty("response_message")
    private String responseMessage;

    @JsonProperty("fraud_score")
    private Double fraudScore;

    @JsonProperty("is_fraud")
    private Boolean isFraud;

    @JsonProperty("card_last_four")
    private String cardLastFour;

    @JsonProperty("card_token")
    private String cardToken;

    @JsonProperty("processed_at")
    private LocalDateTime processedAt;

    @JsonProperty("created_at")
    private LocalDateTime createdAt;

    private String timestamp;

    @JsonProperty("error_message")
    private String errorMessage;

    @JsonProperty("validation_errors")
    private String validationErrors;
}
