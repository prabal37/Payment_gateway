# Claude Code Prompt - Production Ready Payment Gateway

You are a senior software engineer and enterprise architect. Your task is to generate **production-ready code** for a Payment Gateway system based on the following architecture. Refer the architecture from "payment_gateway_architecture_doc.md". Use the architecture exactly as described, without modifying any component or flow. Include all necessary project structure, configuration, and best practices for production.

## Requirements

### 1. Frontend (React)
- Build a Merchant Portal with:
  - Virtual Terminal
  - Batch Upload
  - Transaction Search
- Use modern React (hooks, functional components)
- Implement REST API integration with backend
- Include proper form validation and error handling

### 2. Backend (Spring Boot)
- Implement **REST API** for synchronous transactions:
  - SLA: P99 < 1.5s
  - Connect to Shared Services (Validator, Fraud, Tokenization Vault)
  - Route transactions to appropriate formatter & connector based on type
- Implement **Batch Upload Service** for asynchronous transactions:
  - Accept batch files
  - Publish to Kafka topic `batch.transactions` (30 partitions)
  - Process messages with 30–40 consumers
  - Route processed messages to formatters & connectors
  - Send failed transactions to Dead Letter Queue (DLQ)
- Implement **Router Clusters** for both sync and batch paths, horizontally scalable
- Implement Formatter & Connector Pools:
  - Formatter A → Connector A (ISO 8583 / TCP Socket)
  - Formatter B → Connector B (REST/JSON / HTTPS)
  - Formatter C → Connector C (SOAP/XML)
- Connectors must integrate with:
  - First Data Processor
  - CyberSource
  - Stripe

### 3. Eventing (Kafka)
- Configure topic `batch.transactions` with 30 partitions
- Ensure consumers handle messages idempotently
- Provide dead-letter queue for failed messages

### 4. Database (PostgreSQL)
- Store transactions and merchant data
- Implement schema for transaction history, merchant SOR, and audit logs
- Ensure ACID compliance for critical data

### 5. Shared Services
- Validator (20–50ms)
- Fraud Scoring (80–150ms)
- Tokenization Vault (20–40ms)
- Merchant SOR (10–30ms)
- Integrate services into both sync and batch paths

### 6. Security
- API Gateway with WAF, rate limiting, SSL termination
- Secure HTTPS/TCP/SOAP connections
- Proper authentication & authorization (JWT/OAuth2)
- Tokenization for sensitive payment data

### 7. Production Readiness
- Use Docker for all services
- Provide Kubernetes manifests for deployment (Sync & Batch services, Kafka, DB)
- Include CI/CD scripts (Maven/Gradle)
- Include logging, monitoring, metrics, and tracing
- Horizontal scaling for routers, batch processors, and formatters

### 8. Code Quality & Best Practices
- Modular, clean code
- Unit tests, integration tests
- Proper exception handling and retries
- Configuration via environment variables

### Output Expected
- Project structure for frontend, backend, and shared services
- Sample code for key components (REST API, Batch Processor, Formatter & Connector, Kafka integration)
- Dockerfile, Kubernetes manifests, and CI/CD configuration
- Comments explaining each part of the code and integration
- Instructions to run the system locally and on a Kubernetes cluster

**Important:** Follow the architecture exactly as provided, no deviations in components or flow.

