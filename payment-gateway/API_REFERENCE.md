# Payment Gateway API Reference

## Overview

The Payment Gateway provides REST APIs for payment processing with comprehensive error handling, validation, and monitoring.

## Base URLs

- **Development**: `http://localhost:8080`
- **Production**: `https://api.paymentgateway.com`
- **Batch Service**: `http://localhost:8081`

## Authentication

All API requests require the following headers:

```
Content-Type: application/json
Authorization: Bearer <JWT_TOKEN>
```

For batch operations, use API Key authentication:
```
X-API-Key: <MERCHANT_API_KEY>
```

## HTTP Response Codes

| Code | Meaning |
|------|---------|
| 200 | OK - Request successful |
| 201 | Created - Resource created |
| 202 | Accepted - Request accepted for async processing |
| 400 | Bad Request - Invalid input |
| 401 | Unauthorized - Authentication failed |
| 403 | Forbidden - Permission denied |
| 404 | Not Found - Resource not found |
| 500 | Internal Server Error |

---

## Synchronous Transaction API

### POST /api/v1/transactions

Submit a payment transaction for immediate processing.

**SLA**: P99 < 1.5s, P95 < 1.0s

#### Request

```json
{
  "merchant_id": "MER001",
  "card_number": "4111111111111111",
  "cardholder_name": "John Doe",
  "expiry_month": "12",
  "expiry_year": "2025",
  "cvv": "123",
  "amount": 100.50,
  "currency": "USD",
  "description": "Purchase description",
  "customer_email": "customer@example.com",
  "customer_phone": "+1234567890",
  "order_id": "ORD-123456",
  "processor_preference": "FirstData",
  "idempotency_key": "unique-key-for-duplicate-detection"
}
```

#### Response (Approved)

```json
{
  "transaction_id": "TXN-1699000123456-abc12345",
  "merchant_id": "MER001",
  "amount": 100.50,
  "currency": "USD",
  "status": "APPROVED",
  "processor_name": "FirstData",
  "processor_reference": "FD-9876543210",
  "auth_code": "123456",
  "response_code": "00",
  "response_message": "APPROVED",
  "fraud_score": 0.15,
  "is_fraud": false,
  "card_last_four": "1111",
  "card_token": "token_xxxxx",
  "processed_at": "2024-11-08T10:30:45Z",
  "created_at": "2024-11-08T10:30:42Z"
}
```

#### Response (Declined)

```json
{
  "transaction_id": "TXN-1699000123457-def67890",
  "merchant_id": "MER001",
  "amount": 100.50,
  "currency": "USD",
  "status": "DECLINED",
  "processor_name": "FirstData",
  "processor_reference": "FD-9876543211",
  "response_code": "05",
  "response_message": "DO NOT HONOR",
  "fraud_score": 0.15,
  "is_fraud": false,
  "error_message": "Card was declined by processor",
  "created_at": "2024-11-08T10:31:42Z"
}
```

#### Response (Fraud)

```json
{
  "transaction_id": "TXN-1699000123458-ghi01234",
  "merchant_id": "MER001",
  "amount": 10000.00,
  "currency": "USD",
  "status": "FAILED",
  "fraud_score": 0.92,
  "is_fraud": true,
  "error_message": "Transaction flagged as fraudulent",
  "created_at": "2024-11-08T10:32:42Z"
}
```

#### Response (Error)

```json
{
  "status": "ERROR",
  "error_message": "Validation failed: Invalid card number",
  "validation_errors": "Invalid card number format"
}
```

#### Field Specifications

| Field | Type | Length | Required | Description |
|-------|------|--------|----------|-------------|
| merchant_id | String | 50 | Yes | Unique merchant identifier |
| card_number | String | 13-19 | Yes | PAN (Luhn validated) |
| cardholder_name | String | 2-255 | Yes | Name on card |
| expiry_month | String | 2 | Yes | MM format (01-12) |
| expiry_year | String | 4 | Yes | YYYY format |
| cvv | String | 3-4 | Yes | Card verification code |
| amount | Decimal | | Yes | Transaction amount (>0) |
| currency | String | 3 | Yes | ISO 4217 currency code |
| description | String | 1-500 | Yes | Transaction description |
| customer_email | String | | Yes | Valid email format |
| customer_phone | String | | No | Phone number |
| order_id | String | 50 | No | Merchant's order ID |
| processor_preference | String | | No | FirstData, CyberSource, Stripe |
| idempotency_key | String | | No | For duplicate detection |

#### Error Codes

| Code | Message | Cause |
|------|---------|-------|
| VAL001 | Invalid card number | Luhn check failed |
| VAL002 | Card expired | Expiry date in past |
| VAL003 | Invalid CVV | CVV format incorrect |
| VAL004 | Invalid amount | Amount <= 0 |
| MER001 | Merchant not found | Invalid merchant_id |
| MER002 | Merchant inactive | Merchant suspended/inactive |
| MER003 | Limit exceeded | Daily or transaction limit exceeded |
| FRD001 | Fraud detected | High fraud score |
| PROC001 | Processor error | Processor communication failed |
| PROC002 | Timeout | Processor response timeout |

---

### GET /api/v1/transactions/{transactionId}

Retrieve a previously submitted transaction.

#### Request

```
GET /api/v1/transactions/TXN-1699000123456-abc12345
```

#### Response

```json
{
  "transaction_id": "TXN-1699000123456-abc12345",
  "merchant_id": "MER001",
  "amount": 100.50,
  "currency": "USD",
  "status": "APPROVED",
  "processor_name": "FirstData",
  "processor_reference": "FD-9876543210",
  "auth_code": "123456",
  "response_code": "00",
  "response_message": "APPROVED",
  "fraud_score": 0.15,
  "is_fraud": false,
  "card_last_four": "1111",
  "processed_at": "2024-11-08T10:30:45Z",
  "created_at": "2024-11-08T10:30:42Z"
}
```

---

### GET /api/v1/transactions

List transactions for a merchant (paginated).

#### Query Parameters

| Parameter | Type | Default | Description |
|-----------|------|---------|-------------|
| merchant_id | String | | Required. Merchant identifier |
| status | String | | Optional. Filter by status (APPROVED, DECLINED, FAILED, etc) |
| page | Integer | 0 | Zero-indexed page number |
| size | Integer | 20 | Results per page (max 100) |
| sort | String | created_at,desc | Sort by field |

#### Request

```
GET /api/v1/transactions?merchant_id=MER001&status=APPROVED&page=0&size=50
```

#### Response

```json
{
  "content": [
    {
      "id": 1,
      "transaction_id": "TXN-1699000123456-abc12345",
      "merchant_id": "MER001",
      "amount": 100.50,
      "currency": "USD",
      "status": "APPROVED",
      "processor_name": "FirstData",
      "processor_reference": "FD-9876543210",
      "auth_code": "123456",
      "card_last_four": "1111",
      "created_at": "2024-11-08T10:30:42Z"
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 50,
    "totalElements": 1250,
    "totalPages": 25
  }
}
```

---

## Batch Upload API

### POST /api/v1/batch/upload

Submit batch file for asynchronous processing.

**Returns**: 202 Accepted immediately

#### Request

```
POST /api/v1/batch/upload
Content-Type: multipart/form-data

file: <CSV file>
merchant_id: MER001
```

#### CSV Format

```csv
card_number,expiry_month,expiry_year,cvv,cardholder_name,amount,currency,description,customer_email
4111111111111111,12,2025,123,John Doe,100.00,USD,Purchase,john@example.com
5555555555554444,06,2026,456,Jane Smith,50.50,USD,Refund,jane@example.com
```

#### Response

```json
{
  "batch_id": "BATCH-1699000123456-abc12345",
  "status": "ACCEPTED",
  "message": "Batch submitted for processing",
  "transaction_count": 250
}
```

#### Max File Size
- 10 MB limit
- Max 10,000 transactions per batch
- Processing time: 5-30 minutes depending on volume

---

### GET /api/v1/batch/status/{batchId}

Retrieve batch processing status.

#### Request

```
GET /api/v1/batch/status/BATCH-1699000123456-abc12345
```

#### Response

```json
{
  "batch_id": "BATCH-1699000123456-abc12345",
  "status": "PROCESSING",
  "merchant_id": "MER001",
  "total_transactions": 250,
  "processed_transactions": 180,
  "failed_transactions": 5,
  "progress_percentage": 72,
  "submitted_at": "2024-11-08T10:30:00Z",
  "started_at": "2024-11-08T10:31:00Z",
  "estimated_completion": "2024-11-08T10:45:00Z"
}
```

---

## Health & Status Endpoints

### GET /actuator/health

Get service health status.

#### Response

```json
{
  "status": "UP",
  "components": {
    "db": {
      "status": "UP"
    },
    "kafka": {
      "status": "UP"
    }
  }
}
```

### GET /actuator/metrics

Get service metrics.

#### Key Metrics

```
transaction.processing.time - API response time (milliseconds)
transaction.approved - Count of approved transactions
transaction.declined - Count of declined transactions
transaction.failed - Count of failed transactions
hikaricp.connections - Active database connections
kafka.consumer.lag - Kafka consumer lag (messages)
```

### GET /actuator/prometheus

Prometheus format metrics for monitoring.

---

## Error Handling

All errors follow this format:

```json
{
  "status": "ERROR|FAILED",
  "error_code": "ERR_CODE",
  "error_message": "Human readable message",
  "validation_errors": "Field specific errors",
  "timestamp": "2024-11-08T10:30:42Z"
}
```

### Common Errors

#### Validation Errors (400)
```json
{
  "status": "ERROR",
  "error_code": "VALIDATION_ERROR",
  "validation_errors": {
    "card_number": "Invalid card number",
    "amount": "Amount must be greater than 0"
  }
}
```

#### Authentication Error (401)
```json
{
  "status": "ERROR",
  "error_code": "UNAUTHORIZED",
  "error_message": "Invalid or missing authentication token"
}
```

#### Rate Limit (429)
```json
{
  "status": "ERROR",
  "error_code": "RATE_LIMIT_EXCEEDED",
  "error_message": "Too many requests. Retry after 60 seconds",
  "retry_after": 60
}
```

---

## Rate Limiting

Default rate limits (per merchant):

- **API**: 100 requests/minute
- **Batch**: 10 uploads/minute
- **Concurrent transactions**: 10

Response headers:

```
X-RateLimit-Limit: 100
X-RateLimit-Remaining: 95
X-RateLimit-Reset: 1699000140
```

---

## Idempotency

Prevent duplicate processing using `idempotency_key`:

```json
{
  "merchant_id": "MER001",
  "amount": 100.50,
  "idempotency_key": "unique-request-id-12345"
}
```

The same request with same `idempotency_key` will return cached response for 24 hours.

---

## Webhook Events (Future)

Webhooks for transaction status updates:

```json
{
  "event_type": "transaction.completed",
  "transaction_id": "TXN-1699000123456-abc12345",
  "status": "APPROVED",
  "merchant_id": "MER001",
  "timestamp": "2024-11-08T10:30:45Z"
}
```

---

## Client Libraries

### cURL Example

```bash
curl -X POST http://localhost:8080/api/v1/transactions \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{
    "merchant_id": "MER001",
    "card_number": "4111111111111111",
    "cardholder_name": "John Doe",
    "expiry_month": "12",
    "expiry_year": "2025",
    "cvv": "123",
    "amount": 100.50,
    "currency": "USD",
    "description": "Test transaction",
    "customer_email": "customer@example.com"
  }'
```

### Python Example

```python
import requests

url = 'http://localhost:8080/api/v1/transactions'
headers = {
    'Content-Type': 'application/json',
    'Authorization': 'Bearer YOUR_JWT_TOKEN'
}
payload = {
    'merchant_id': 'MER001',
    'card_number': '4111111111111111',
    'cardholder_name': 'John Doe',
    'expiry_month': '12',
    'expiry_year': '2025',
    'cvv': '123',
    'amount': 100.50,
    'currency': 'USD',
    'description': 'Test transaction',
    'customer_email': 'customer@example.com'
}

response = requests.post(url, json=payload, headers=headers)
print(response.json())
```

---

## Support

For API support:
- Documentation: https://docs.paymentgateway.com
- Status: https://status.paymentgateway.com
- Email: support@paymentgateway.com
- Slack: #payment-gateway channel
