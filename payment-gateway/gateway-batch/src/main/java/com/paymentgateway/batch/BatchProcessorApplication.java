package com.paymentgateway.batch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.kafka.annotation.EnableKafka;

/**
 * Batch Processor Application - Main Entry Point
 *
 * Asynchronous batch transaction processing service
 *
 * Responsibilities:
 * - Listen to Kafka topic: batch.transactions (30 partitions)
 * - Process batch transactions with 30-40 consumer instances
 * - Achieve ~2,000 TPS throughput
 * - Orchestrate shared services for each transaction
 * - Route to appropriate payment processors
 * - Send failed transactions to Dead Letter Queue
 */
@SpringBootApplication
@EnableKafka
@ComponentScan(basePackages = {"com.paymentgateway"})
public class BatchProcessorApplication {

    public static void main(String[] args) {
        SpringApplication.run(BatchProcessorApplication.class, args);
    }
}
