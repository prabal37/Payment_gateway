package com.paymentgateway.shared.service;

import com.paymentgateway.shared.dto.PaymentRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * ValidatorService - Performs business and format validation on payment requests.
 * Target latency: 20-50ms
 *
 * Validations performed:
 * - Card number (Luhn algorithm)
 * - Expiry date
 * - CVV format
 * - Cardholder name
 * - Amount validation
 */
@Slf4j
@Service
public class ValidatorService {

    private static final Pattern CARD_PATTERN = Pattern.compile("^[0-9]{13,19}$");
    private static final Pattern CVV_PATTERN = Pattern.compile("^[0-9]{3,4}$");
    private static final Pattern NAME_PATTERN = Pattern.compile("^[a-zA-Z\\s'-]{2,}$");

    /**
     * Validates a payment request
     * @param request PaymentRequest to validate
     * @return List of validation errors (empty if valid)
     */
    public List<String> validate(PaymentRequest request) {
        long startTime = System.currentTimeMillis();
        List<String> errors = new ArrayList<>();

        try {
            // Validate card number
            if (!isValidCardNumber(request.getCardNumber())) {
                errors.add("Invalid card number format or failed Luhn check");
            }

            // Validate expiry date
            if (!isValidExpiryDate(request.getExpiryMonth(), request.getExpiryYear())) {
                errors.add("Card has expired or invalid expiry date");
            }

            // Validate CVV
            if (!CVV_PATTERN.matcher(request.getCvv()).matches()) {
                errors.add("Invalid CVV format");
            }

            // Validate cardholder name
            if (!NAME_PATTERN.matcher(request.getCardholderName()).matches()) {
                errors.add("Invalid cardholder name");
            }

            // Validate amount
            if (request.getAmount() == null || request.getAmount().compareTo(java.math.BigDecimal.ZERO) <= 0) {
                errors.add("Amount must be greater than zero");
            }

            // Validate currency
            if (request.getCurrency() == null || !request.getCurrency().matches("^[A-Z]{3}$")) {
                errors.add("Invalid currency code");
            }

            long duration = System.currentTimeMillis() - startTime;
            if (duration > 50) {
                log.warn("Validator service exceeded SLA: {}ms", duration);
            }

        } catch (Exception e) {
            log.error("Error during validation", e);
            errors.add("Validation service error: " + e.getMessage());
        }

        return errors;
    }

    /**
     * Validates card number using Luhn algorithm
     */
    private boolean isValidCardNumber(String cardNumber) {
        if (!CARD_PATTERN.matcher(cardNumber).matches()) {
            return false;
        }
        return luhnCheck(cardNumber);
    }

    /**
     * Luhn algorithm for card number validation
     */
    private boolean luhnCheck(String cardNumber) {
        int sum = 0;
        boolean isEven = false;

        for (int i = cardNumber.length() - 1; i >= 0; i--) {
            int digit = Character.getNumericValue(cardNumber.charAt(i));

            if (isEven) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }

            sum += digit;
            isEven = !isEven;
        }

        return sum % 10 == 0;
    }

    /**
     * Validates card expiry date
     */
    private boolean isValidExpiryDate(String month, String year) {
        try {
            int monthInt = Integer.parseInt(month);
            int yearInt = Integer.parseInt(year);

            if (monthInt < 1 || monthInt > 12) {
                return false;
            }

            YearMonth expiryYearMonth = YearMonth.of(yearInt, monthInt);
            YearMonth currentYearMonth = YearMonth.now();

            // Card is valid if it expires at the end of the month or later
            return !expiryYearMonth.isBefore(currentYearMonth);
        } catch (Exception e) {
            log.debug("Invalid expiry date format", e);
            return false;
        }
    }

    /**
     * Quick validation for critical fields only (used in batch processing)
     */
    public boolean isQuickValid(PaymentRequest request) {
        return request.getAmount() != null && request.getAmount().compareTo(java.math.BigDecimal.ZERO) > 0
                && request.getCurrency() != null && !request.getCurrency().isEmpty()
                && request.getMerchantId() != null && !request.getMerchantId().isEmpty();
    }
}
