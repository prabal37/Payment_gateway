package com.paymentgateway.connectors.service;

import com.paymentgateway.shared.dto.PaymentResponse;

/**
 * PaymentConnector - Interface for payment processor connectors
 *
 * Communicates with actual payment processors using their specific protocols
 */
public interface PaymentConnector {

    /**
     * Sends payment request to processor
     *
     * @param formattedRequest Request in processor-specific format
     * @return Response from processor
     */
    PaymentResponse send(String formattedRequest);

    /**
     * Gets connector type identifier
     *
     * @return Connector type (A, B, or C)
     */
    String getConnectorType();

    /**
     * Gets target processor name
     *
     * @return Processor name
     */
    String getProcessorName();

    /**
     * Checks if processor is available
     *
     * @return true if processor is reachable
     */
    boolean isAvailable();
}
