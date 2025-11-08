package com.paymentgateway.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

/**
 * Payment Gateway API Application - Main Entry Point
 *
 * Synchronous transaction processing service with <1.5s SLA
 *
 * Responsibilities:
 * - Handle REST API requests for payment transactions
 * - Orchestrate shared services (validation, fraud, tokenization)
 * - Route transactions to appropriate payment processors
 * - Store transaction results in database
 */
@SpringBootApplication
@ComponentScan(basePackages = {"com.paymentgateway"})
public class PaymentGatewayApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaymentGatewayApiApplication.class, args);
    }
}
