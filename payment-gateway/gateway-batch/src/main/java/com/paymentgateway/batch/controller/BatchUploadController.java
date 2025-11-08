package com.paymentgateway.batch.controller;

import com.paymentgateway.batch.service.BatchUploadService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

/**
 * BatchUploadController - REST API for batch file uploads
 *
 * Endpoints:
 * - POST /api/v1/batch/upload - Upload batch file (returns 202 Accepted)
 *
 * The controller accepts batch files and returns immediately with a batch ID.
 * Processing happens asynchronously via Kafka.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/batch")
@AllArgsConstructor
@CrossOrigin(origins = "*", maxAge = 3600)
public class BatchUploadController {

    private final BatchUploadService batchUploadService;

    /**
     * Upload batch file for processing
     * Returns 202 Accepted immediately
     * Processing happens asynchronously via Kafka
     *
     * @param file CSV file containing transactions
     * @param merchantId Merchant submitting the batch
     * @return Batch ID for tracking
     */
    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> uploadBatch(
            @RequestParam("file") MultipartFile file,
            @RequestParam("merchant_id") String merchantId) {

        log.info("Batch upload request received. Merchant: {}, File: {}", merchantId, file.getOriginalFilename());

        try {
            // Validate file
            if (file.isEmpty()) {
                log.warn("Empty file uploaded");
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "File is empty"));
            }

            if (!isValidCsvFile(file.getOriginalFilename())) {
                log.warn("Invalid file type: {}", file.getOriginalFilename());
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Only CSV files are supported"));
            }

            // Process batch upload
            String batchId = batchUploadService.processBatchUpload(file, merchantId);

            Map<String, Object> response = new HashMap<>();
            response.put("batch_id", batchId);
            response.put("status", "ACCEPTED");
            response.put("message", "Batch submitted for processing");

            log.info("Batch upload accepted. Batch ID: {}", batchId);

            return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);

        } catch (Exception e) {
            log.error("Error processing batch upload", e);

            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            errorResponse.put("status", "FAILED");

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * Get batch status
     * @param batchId Batch ID to query
     * @return Batch processing status
     */
    @GetMapping("/status/{batchId}")
    public ResponseEntity<Map<String, Object>> getBatchStatus(@PathVariable String batchId) {
        log.info("Batch status request. Batch ID: {}", batchId);

        // In production: query batch processing status from database
        Map<String, Object> response = new HashMap<>();
        response.put("batch_id", batchId);
        response.put("status", "PROCESSING");
        response.put("message", "Batch is being processed");

        return ResponseEntity.ok(response);
    }

    /**
     * Validates CSV file
     */
    private boolean isValidCsvFile(String filename) {
        return filename != null && filename.toLowerCase().endsWith(".csv");
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Batch Upload Service is healthy");
    }
}
