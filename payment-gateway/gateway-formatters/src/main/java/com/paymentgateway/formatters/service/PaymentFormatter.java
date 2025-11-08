package com.paymentgateway.formatters.service;

import com.paymentgateway.shared.dto.PaymentRequest;

/**
 * PaymentFormatter - Interface for payment request formatters
 *
 * Converts standardized PaymentRequest into processor-specific format
 */
public interface PaymentFormatter {

    /**
     * Formats payment request for specific processor
     *
     * @param request StandardPaymentRequest
     * @return Formatted request string
     */
    String format(PaymentRequest request);

    /**
     * Gets formatter type identifier
     *
     * @return Formatter type (A, B, or C)
     */
    String getFormatterType();

    /**
     * Gets target processor name
     *
     * @return Processor name
     */
    String getProcessorName();
}
