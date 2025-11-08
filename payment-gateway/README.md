# Production-Ready Payment Gateway

A comprehensive, enterprise-grade payment gateway system supporting both real-time synchronous and asynchronous batch transaction processing. Built with Spring Boot, React, PostgreSQL, and Kafka.

## Architecture Overview

The system follows a strictly segregated architecture with:

- **Synchronous Path**: REST API with <1.5s P99 SLA
- **Asynchronous Path**: Kafka-based batch processing with 30 partitions and 30-40 consumers
- **Shared Services**: Validator, Fraud Detection, Tokenization Vault, Merchant SOR
- **Multiple Payment Processors**: First Data (ISO 8583), CyberSource (REST/JSON), Stripe (SOAP/XML)
- **Merchant Portal**: React-based UI for Virtual Terminal, Batch Upload, Transaction Search

## Project Structure

```
payment-gateway/
├── gateway-api/                    # REST API Service (Sync)
│   ├── src/main/java/
│   │   ├── controller/            # REST API endpoints
│   │   ├── service/               # Business logic
│   │   └── resources/             # Configuration & migrations
│   └── pom.xml
├── gateway-batch/                  # Batch Processing Service
│   ├── src/main/java/
│   │   ├── controller/            # Batch upload endpoints
│   │   ├── service/               # Batch processing logic
│   │   └── resources/
│   └── pom.xml
├── gateway-shared/                 # Shared Services & Models
│   ├── src/main/java/
│   │   ├── model/                 # JPA entities
│   │   ├── dto/                   # Data transfer objects
│   │   ├── service/               # Shared services
│   │   └── repository/            # Data access layer
│   └── pom.xml
├── gateway-formatters/             # Request Formatters
│   └── pom.xml
├── gateway-connectors/             # Payment Processor Connectors
│   └── pom.xml
├── merchant-portal/                # React Frontend
│   ├── src/
│   │   ├── pages/                 # React pages
│   │   ├── components/            # React components
│   │   └── App.tsx
│   └── package.json
├── kubernetes/                     # K8s manifests
│   ├── postgres-deployment.yml
│   ├── kafka-deployment.yml
│   ├── payment-gateway-api-deployment.yml
│   └── payment-gateway-batch-deployment.yml
├── Dockerfile
├── pom.xml
└── README.md
```

## Technology Stack

| Component | Technology |
|-----------|-----------|
| **Frontend** | React 18 + TypeScript + Tailwind CSS |
| **Backend** | Spring Boot 3.1 + Spring Data JPA |
| **Messaging** | Apache Kafka (30 partitions) |
| **Database** | PostgreSQL 15 |
| **Formatters** | ISO 8583, REST/JSON, SOAP/XML |
| **Connectors** | First Data, CyberSource, Stripe |
| **Containerization** | Docker + Kubernetes |
| **Monitoring** | Micrometer + Prometheus |

## Key Features

### 1. Synchronous Transaction Processing
- REST API with sub-1.5s P99 SLA
- Request validation, fraud detection, tokenization
- Multiple processor support with automatic routing
- Real-time response to merchants

### 2. Asynchronous Batch Processing
- CSV file upload support
- Kafka-based message queue (30 partitions)
- 30-40 consumer instances for horizontal scaling
- ~2,000 TPS throughput
- Dead Letter Queue for failed transactions

### 3. Shared Services
- **Validator**: 20-50ms latency
- **Fraud Scoring**: 80-150ms latency
- **Tokenization Vault**: 20-40ms latency, secure card storage
- **Merchant SOR**: 10-30ms latency, merchant configuration

### 4. Payment Processor Integration
- **First Data**: ISO 8583 over TCP Socket
- **CyberSource**: REST/JSON over HTTPS
- **Stripe**: SOAP/XML protocol
- Processor-specific request formatting
- Error handling and retries

### 5. Merchant Portal
- Virtual Terminal for single transactions
- Batch upload with CSV parsing
- Transaction search and history
- Dashboard with real-time metrics
- Fraud detection visualization

## Quick Start

### Prerequisites
- Docker & Docker Compose
- Kubernetes cluster (optional, for production deployment)
- Java 17+
- Node.js 16+ (for frontend)
- Maven 3.8+

### Local Development

#### 1. Build Backend
```bash
cd payment-gateway
mvn clean package -DskipTests
```

#### 2. Start Database and Kafka
```bash
docker-compose up -d
```

#### 3. Run API Service
```bash
java -jar gateway-api/target/gateway-api-1.0.0.jar
```

API runs on `http://localhost:8080`

#### 4. Run Batch Service
```bash
java -jar gateway-batch/target/gateway-batch-1.0.0.jar
```

Batch service runs on `http://localhost:8081`

#### 5. Build & Run Frontend
```bash
cd merchant-portal
npm install
npm start
```

Portal runs on `http://localhost:3000`

## API Endpoints

### Sync API (Port 8080)

#### Submit Payment Transaction
```bash
POST /api/v1/transactions
Content-Type: application/json

{
  "merchant_id": "MER001",
  "card_number": "4111111111111111",
  "cardholder_name": "John Doe",
  "expiry_month": "12",
  "expiry_year": "2025",
  "cvv": "123",
  "amount": 100.50,
  "currency": "USD",
  "description": "Purchase",
  "customer_email": "customer@example.com"
}
```

#### Get Transaction Status
```bash
GET /api/v1/transactions/{transactionId}
```

#### List Transactions
```bash
GET /api/v1/transactions?merchant_id=MER001&status=APPROVED&page=0&size=50
```

### Batch API (Port 8081)

#### Upload Batch File
```bash
POST /api/v1/batch/upload
Content-Type: multipart/form-data

file: <CSV file>
merchant_id: MER001
```

#### Get Batch Status
```bash
GET /api/v1/batch/status/{batchId}
```

## Database Schema

### Transactions Table
- `transaction_id` (unique)
- `merchant_id`
- `amount`, `currency`
- `status` (PENDING, SUBMITTED, PROCESSING, APPROVED, DECLINED, FAILED)
- `card_token`, `card_last_four`
- `processor_name`, `processor_reference`, `processor_auth_code`
- `fraud_score`, `is_fraud`
- `batch_id`, `is_batch_processed`
- Timestamps and audit fields

### Merchants Table
- `merchant_id` (unique)
- `merchant_code`
- `api_key`, `api_secret`
- `preferred_processor`
- `daily_limit`, `transaction_limit`
- `fraud_threshold`
- `enable_batch_processing`

### Support Tables
- `audit_logs`: Transaction audit trail
- `fraud_flags`: Fraud review history
- `failed_batches`: Failed transaction tracking

## Kafka Topics

### batch.transactions
- **Partitions**: 30
- **Replication Factor**: 3
- **Retention**: 7 days
- **Consumer Group**: batch-processor-group
- **Consumers**: 30-40 instances

### batch.transactions.dlq
- **Partitions**: 3
- **Replication Factor**: 3
- **Retention**: 30 days
- **Purpose**: Dead Letter Queue for failed messages

## Configuration

### Environment Variables
```bash
# Database
DB_HOST=localhost
DB_PORT=5432
DB_NAME=paymentgateway
DB_USER=postgres
DB_PASSWORD=postgres

# Kafka
KAFKA_BROKERS=localhost:9092

# Security
JWT_SECRET=your-secret-key
ADMIN_PASSWORD=admin123

# Server
SERVER_PORT=8080
```

### Application Properties
- See `gateway-api/src/main/resources/application.yml`
- See `gateway-batch/src/main/resources/application.yml`

## Kubernetes Deployment

### 1. Create Namespace
```bash
kubectl apply -f kubernetes/postgres-deployment.yml
```

### 2. Deploy Database
```bash
kubectl apply -f kubernetes/postgres-deployment.yml
```

### 3. Deploy Kafka
```bash
kubectl apply -f kubernetes/kafka-deployment.yml
```

### 4. Deploy API Service
```bash
kubectl apply -f kubernetes/payment-gateway-api-deployment.yml
```

### 5. Deploy Batch Service
```bash
kubectl apply -f kubernetes/payment-gateway-batch-deployment.yml
```

### Verify Deployment
```bash
kubectl get pods -n payment-gateway
kubectl logs -n payment-gateway deployment/payment-gateway-api
```

## Monitoring & Observability

### Metrics Endpoints
- `/actuator/health` - Health check
- `/actuator/metrics` - Application metrics
- `/actuator/prometheus` - Prometheus format

### Key Metrics
- `transaction.processing.time` - API response time
- `transaction.approved` - Approved transaction count
- `transaction.declined` - Declined transaction count
- `transaction.failed` - Failed transaction count
- Kafka consumer lag

### Logging
- All services log to `logs/` directory
- Structured logging for tracing
- Separate logs for API and Batch services

## Testing

### Unit Tests
```bash
mvn test
```

### Integration Tests
```bash
mvn verify
```

### Performance Testing
- Load test with ApacheBench or JMeter
- Monitor SLA compliance (P99 < 1.5s for sync)
- Validate throughput (2K TPS for batch)

## Security Considerations

1. **API Security**
   - JWT token authentication
   - API key validation
   - Rate limiting per merchant
   - HTTPS/TLS encryption

2. **Card Data Security**
   - Tokenization for card numbers
   - Never store full card numbers
   - PCI DSS compliance
   - Encryption at rest and in transit

3. **Merchant Validation**
   - Merchant SOR lookup
   - Daily/transaction limits
   - Fraud threshold configuration
   - Batch processing authorization

4. **Infrastructure**
   - Network policies in Kubernetes
   - Pod security policies
   - Resource limits
   - Pod disruption budgets

## Horizontal Scaling

### API Service Scaling
- Minimum replicas: 3
- Maximum replicas: 10
- HPA based on CPU/Memory

### Batch Service Scaling
- Minimum replicas: 5 (matching Kafka partitions + buffer)
- Maximum replicas: 40
- HPA based on CPU/Memory
- Pod anti-affinity for distribution

### Database Scaling
- Read replicas for query scaling
- Connection pooling (max 20)
- Prepared statement caching

### Kafka Scaling
- 30 partitions for batch processing
- Consumer group with 30-40 instances
- Partition key = batch ID (colocation)

## Error Handling

### Transaction Failures
1. Validation errors → 400 Bad Request
2. Merchant not found → 401 Unauthorized
3. Processing error → 500 Internal Server Error
4. Batch messages → Dead Letter Queue for retry

### Retry Strategy
- API: Idempotency key for duplicate detection
- Batch: Max retries with exponential backoff
- DLQ: Manual intervention for persistent failures

## Performance Targets

| Metric | Target |
|--------|--------|
| Sync API P99 | <1.5s |
| Sync API P95 | <1.0s |
| Batch Throughput | 2,000 TPS |
| Fraud Detection | 80-150ms |
| Tokenization | 20-40ms |
| Validation | 20-50ms |
| Merchant SOR | 10-30ms |

## Future Enhancements

1. **Advanced Fraud Detection**
   - Machine learning models
   - Card velocity analysis
   - Geographical anomaly detection

2. **Additional Processors**
   - PayPal integration
   - Square integration
   - Adyen support

3. **Enhanced Reporting**
   - Real-time dashboards
   - Settlement reconciliation
   - Chargeback tracking

4. **Payment Methods**
   - Digital wallets (Apple Pay, Google Pay)
   - ACH transfers
   - Wire transfers

## Contributing

Follow these guidelines:
1. Create feature branch: `git checkout -b feature/your-feature`
2. Write tests for new code
3. Follow code style (checkstyle)
4. Create pull request with description

## License

MIT License - See LICENSE file

## Support

For issues or questions:
1. Check documentation
2. Review error logs
3. Contact platform team

## Production Checklist

Before deploying to production:

- [ ] Update all default passwords and secrets
- [ ] Configure external payment processor API credentials
- [ ] Set up SSL/TLS certificates
- [ ] Configure monitoring and alerting
- [ ] Set up backup and disaster recovery
- [ ] Load test with expected traffic
- [ ] Review security scan results
- [ ] Audit database for PCI compliance
- [ ] Configure merchant API rate limits
- [ ] Set up log aggregation and retention
