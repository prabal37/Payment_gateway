-- ============================================================================
-- Payment Gateway Database Schema
-- ============================================================================

-- Create merchants table (Source of Record - SOR)
CREATE TABLE merchants (
    id BIGSERIAL PRIMARY KEY,
    merchant_code VARCHAR(50) UNIQUE NOT NULL,
    merchant_id VARCHAR(100) UNIQUE NOT NULL,
    merchant_name VARCHAR(255) NOT NULL,
    contact_email VARCHAR(255) NOT NULL,
    contact_phone VARCHAR(20),
    api_key VARCHAR(255) NOT NULL,
    api_secret VARCHAR(255) NOT NULL,
    status VARCHAR(50) DEFAULT 'ACTIVE',
    preferred_processor VARCHAR(50),
    daily_limit BIGINT,
    transaction_limit BIGINT,
    fraud_threshold DECIMAL(3,2),
    enable_batch_processing BOOLEAN DEFAULT true,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Create transactions table
CREATE TABLE transactions (
    id BIGSERIAL PRIMARY KEY,
    transaction_id VARCHAR(100) UNIQUE NOT NULL,
    merchant_id VARCHAR(100) NOT NULL,
    amount NUMERIC(15, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    status VARCHAR(50) NOT NULL,
    card_token VARCHAR(255),
    card_last_four VARCHAR(4),
    processor_name VARCHAR(50),
    processor_reference VARCHAR(255),
    processor_auth_code VARCHAR(50),
    response_code VARCHAR(10),
    response_message TEXT,
    fraud_score DECIMAL(3,2),
    is_fraud BOOLEAN DEFAULT false,
    validation_errors TEXT,
    batch_id VARCHAR(100),
    is_batch_processed BOOLEAN DEFAULT false,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMP
);

-- Create indexes for better query performance
CREATE INDEX idx_transactions_merchant_id ON transactions(merchant_id);
CREATE INDEX idx_transactions_transaction_id ON transactions(transaction_id);
CREATE INDEX idx_transactions_created_at ON transactions(created_at);
CREATE INDEX idx_transactions_status ON transactions(status);
CREATE INDEX idx_transactions_batch_id ON transactions(batch_id);
CREATE INDEX idx_transactions_processor_reference ON transactions(processor_reference);
CREATE INDEX idx_merchants_merchant_id ON merchants(merchant_id);
CREATE INDEX idx_merchants_merchant_code ON merchants(merchant_code);
CREATE INDEX idx_merchants_status ON merchants(status);

-- Create audit_logs table
CREATE TABLE audit_logs (
    id BIGSERIAL PRIMARY KEY,
    entity_type VARCHAR(50),
    entity_id VARCHAR(100),
    action VARCHAR(50),
    changed_by VARCHAR(255),
    old_values TEXT,
    new_values TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_logs_entity_id ON audit_logs(entity_id);
CREATE INDEX idx_audit_logs_created_at ON audit_logs(created_at);

-- Create fraud_flags table
CREATE TABLE fraud_flags (
    id BIGSERIAL PRIMARY KEY,
    transaction_id VARCHAR(100) NOT NULL,
    fraud_score DECIMAL(3,2),
    is_fraud BOOLEAN,
    review_status VARCHAR(50),
    reviewer_notes TEXT,
    reviewed_by VARCHAR(255),
    reviewed_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_fraud_flags_transaction_id ON fraud_flags(transaction_id);
CREATE INDEX idx_fraud_flags_is_fraud ON fraud_flags(is_fraud);

-- Create failed_batches table for tracking batch processing failures
CREATE TABLE failed_batches (
    id BIGSERIAL PRIMARY KEY,
    batch_id VARCHAR(100),
    merchant_id VARCHAR(100),
    transaction_id VARCHAR(100),
    error_message TEXT,
    retry_count INT DEFAULT 0,
    last_retry_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_failed_batches_batch_id ON failed_batches(batch_id);
CREATE INDEX idx_failed_batches_merchant_id ON failed_batches(merchant_id);

-- Insert sample merchants
INSERT INTO merchants (merchant_code, merchant_id, merchant_name, contact_email, contact_phone,
                       api_key, api_secret, status, preferred_processor, daily_limit,
                       transaction_limit, fraud_threshold, enable_batch_processing)
VALUES
    ('MERCHANT001', 'MER001', 'Test Merchant 1', 'merchant1@example.com', '1234567890',
     'api_key_1', 'api_secret_1', 'ACTIVE', 'FirstData', 100000000, 1000000, 0.7, true),
    ('MERCHANT002', 'MER002', 'Test Merchant 2', 'merchant2@example.com', '0987654321',
     'api_key_2', 'api_secret_2', 'ACTIVE', 'CyberSource', 500000000, 5000000, 0.8, true),
    ('MERCHANT003', 'MER003', 'Test Merchant 3', 'merchant3@example.com', '5555555555',
     'api_key_3', 'api_secret_3', 'ACTIVE', 'Stripe', 250000000, 2500000, 0.75, true);

-- ============================================================================
-- Kafka Topics Configuration (should be applied separately via Kafka CLI)
-- ============================================================================
--
-- Create Topics:
-- kafka-topics --bootstrap-server localhost:9092 \
--   --create --topic batch.transactions \
--   --partitions 30 --replication-factor 3 --config retention.ms=604800000
--
-- kafka-topics --bootstrap-server localhost:9092 \
--   --create --topic batch.transactions.dlq \
--   --partitions 3 --replication-factor 3 --config retention.ms=2592000000
--
-- ============================================================================
