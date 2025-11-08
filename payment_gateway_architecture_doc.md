# Payment Gateway Architecture – Mixed Workload with Merchant Portal

## 1. Overview
The Payment Gateway is designed to support both synchronous (real-time) and asynchronous (batch) workloads from merchants. It integrates a merchant-facing portal, REST APIs, batch processing services, shared services, and multiple payment processors, ensuring high performance, scalability, and reliability.

The architecture leverages modern technologies:
- **Frontend:** React (Merchant Portal)  
- **Backend:** Spring Boot (REST and Batch services)  
- **Database:** PostgreSQL  
- **Eventing:** Apache Kafka  
- **Payment Processors:** First Data, CyberSource, Stripe  

---

## 2. Actors & Entry Points

### 2.1 Merchants
- Merchants interact with the system via:
  - **REST API:** For synchronous real-time transactions.
  - **Batch File Upload:** For bulk asynchronous transaction processing.
  
### 2.2 Merchant Portal
- Built using **React**, providing:
  - Virtual Terminal  
  - Batch Upload  
  - Transaction Search  

### 2.3 API Gateway
- Security & traffic management:
  - Web Application Firewall (WAF)  
  - Rate Limiting  
  - SSL Termination  

---

## 3. Synchronous Path (Real-Time Processing)

### 3.1 Components
- **Merchant REST API (Spring Boot):**
  - Handles synchronous transaction requests  
  - Performance SLA: **P99 < 1.5s**  

- **Router Cluster (Sync):**
  - Horizontally scalable request routing  
  - Balances load across formatter & connector pools  

- **Formatter & Connector Pools (Sync):**
  | Formatter | Connector | Protocol |
  |-----------|-----------|---------|
  | Formatter A | Connector A | ISO 8583 / TCP Socket |
  | Formatter B | Connector B | REST / JSON / HTTPS |
  | Formatter C | Connector C | SOAP / XML |

- **Payment Processors:**
  - First Data Processor  
  - CyberSource  
  - Stripe  

### 3.2 Flow
1. Merchant portal or direct REST request → API Gateway  
2. API Gateway → REST API  
3. REST API → Shared Services (Validator, Fraud, Tokenization)  
4. REST API → Router Cluster → Formatter & Connector Pools → Payment Processors  

---

## 4. Asynchronous Batch Path

### 4.1 Components
- **Batch Upload Service (Spring Boot):**
  - Accepts batch files  
  - Response: 202 Accepted  

- **Kafka Event Bus:**
  - Topic: `batch.transactions` with **30 partitions**  
  - Event-driven processing ensures scalability  

- **Batch Processor:**
  - 30–40 consumers  
  - Throughput: ~2,000 TPS  

- **Dead Letter Queue (DLQ):**
  - Stores failed transactions for retry  

- **Router Cluster (Batch):**
  - Horizontally scalable  
  - Optionally connected to **buffer queue** for burst handling  

- **Formatter & Connector Pools (Batch):**
  | Formatter | Connector | Protocol |
  |-----------|-----------|---------|
  | Formatter A | Connector A | ISO 8583 / TCP Socket |
  | Formatter B | Connector B | REST / JSON / HTTPS |
  | Formatter C | Connector C | SOAP / XML |

- **Payment Processors:**
  - First Data Processor  
  - CyberSource  
  - Stripe  

### 4.2 Flow
1. Merchant uploads batch → API Gateway  
2. API Gateway → Batch Upload Service  
3. Batch Upload Service → Kafka topic  
4. Kafka → Batch Processor → Shared Services / Router Cluster  
5. Router Cluster → Optional Queue → Formatter & Connector Pools → Payment Processors  
6. Failed transactions → Dead Letter Queue  

---

## 5. Shared Services
| Service | Function | Latency |
|---------|---------|--------|
| Tokenization Vault | Secure storage of sensitive card data | 20–40ms |
| Validator | Business and format validation | 20–50ms |
| Merchant SOR | Source of record for merchant info | 10–30ms |
| Fraud Scoring | Risk assessment and scoring | 80–150ms |
| PostgreSQL DB | Transactions & Merchant Data persistence | — |

---

## 6. Scalability & Performance
- **Horizontal scaling** at Router Clusters and Batch Processors ensures high throughput.  
- **Kafka** provides partitioned processing for batch workloads.  
- **Optional queue** in the batch path helps buffer sudden bursts without overloading formatters.  
- **Synchronous path** SLA ensures sub-1.5s P99 response times.  

---

## 7. Security
- WAF at API Gateway to prevent common attacks.  
- HTTPS and secure protocols (TCP/HTTPS/SOAP) for connector communication.  
- Tokenization Vault secures sensitive payment data.  
- Rate limiting and throttling protect against merchant misuse or spikes.  

---

## 8. Technology Stack
| Layer | Technology |
|-------|------------|
| Frontend | React |
| Backend (Sync & Batch) | Spring Boot |
| Eventing / Messaging | Apache Kafka |
| Database | PostgreSQL |
| Payment Processors | First Data, CyberSource, Stripe |

---

## 9. Architecture Diagram
```mermaid
graph TB
    %% Payment Gateway Architecture - Mixed Workload with Merchant Portal
    
    %% Merchants
    MERCHANTS[🏪 Merchants]
    
    %% Merchant Portal
    MERCHANT_PORTAL["💻 Merchant Portal (React)<br/>Virtual Terminal, Batch Upload, Transaction Search"]
    
    %% API Gateway
    API_GW["🛡️ API Gateway<br/>WAF + Rate Limiting"]
    
    %% Sync Path
    subgraph SYNC_PATH["🔵 Synchronous Path"]
        REST_API["⚡ Merchant REST API (Spring Boot)<br/>P99 < 1.5s"]
        ROUTER_SYNC["🖧 Router Cluster - Sync<br/>Horizontal Scaling"]
        
        %% Formatter & Connector Pools - Sync
        subgraph FORMATTER_CONNECTOR_SYNC["Formatter & Connector Pools - Sync"]
            FMT_A_SYNC["Formatter A - ISO 8583"] --> CONN_A_SYNC["Connector A - TCP Socket ⚡"]
            FMT_B_SYNC["Formatter B - REST/JSON"] --> CONN_B_SYNC["Connector B - HTTPS 🔐"]
            FMT_C_SYNC["Formatter C - SOAP/XML"] --> CONN_C_SYNC["Connector C - SOAP 🔌"]
        end
    end
    CONN_A_SYNC --> PROC_A["💳 First Data Processor"]
    CONN_B_SYNC --> PROC_B["💳 CyberSource"]
    CONN_C_SYNC --> PROC_C["💳 Stripe"]
    
    %% Batch Path
    subgraph BATCH_PATH["🟢 Asynchronous Batch Path"]
        subgraph BATCH_LAYER["🟢 Batch Processing Layer"]
            BATCH_API["📂 Batch Upload Service (Spring Boot)<br/>202 Accepted"]
            KAFKA["⚡ Kafka - batch.transactions - 30 Partitions"]
            BATCH_PROC["📈 Batch Processor - 30-40 Consumers - 2K TPS"]
            DLQ_BATCH["🛑 Dead Letter Queue - Failed Transactions"]
        end
        
        ROUTER_BATCH["🖧 Router Cluster - Batch<br/>Horizontal Scaling"]
        QUEUE_BATCH["🪣 Optional Queue<br/>Buffer for Burst/Formatter Bottleneck"]
        
        %% Formatter & Connector Pools - Batch
        subgraph FORMATTER_CONNECTOR_BATCH["Formatter & Connector Pools - Batch"]
            FMT_A_BATCH["Formatter A - ISO 8583"] --> CONN_A_BATCH["Connector A - TCP Socket ⚡"]
            FMT_B_BATCH["Formatter B - REST/JSON"] --> CONN_B_BATCH["Connector B - HTTPS 🔐"]
            FMT_C_BATCH["Formatter C - SOAP/XML"] --> CONN_C_BATCH["Connector C - SOAP 🔌"]
        end
    end
    CONN_A_BATCH --> PROC_A_B["💳 First Data Processor"]
    CONN_B_BATCH --> PROC_B_B["💳 CyberSource"]
    CONN_C_BATCH --> PROC_C_B["💳 Stripe"]
    
    %% Shared Services
    subgraph GATEWAY_SHARED_SERVICE["🔧 Shared Services"]
        VAULT["🔒 Tokenization Vault - 20-40ms"]
        VALIDATOR["✅ Validator - 20-50ms"]
        MERCHANT_SOR["📋 Merchant SOR - 10-30ms"]
        FRAUD["⚠️ Fraud Scoring - 80-150ms"]
        DB["🗄️ PostgreSQL DB - Transactions & Merchant Data"]
    end
    
    %% Connections - Sync
    MERCHANTS -->|Sync Requests| API_GW
    MERCHANT_PORTAL -->|REST API Calls| REST_API
    API_GW --> REST_API
    REST_API --> GATEWAY_SHARED_SERVICE
    REST_API --> ROUTER_SYNC
    ROUTER_SYNC --> FMT_A_SYNC
    ROUTER_SYNC --> FMT_B_SYNC
    ROUTER_SYNC --> FMT_C_SYNC
    
    %% Connections - Batch
    MERCHANTS -->|Batch File| API_GW
    API_GW --> BATCH_API
    BATCH_API --> KAFKA
    KAFKA --> BATCH_PROC
    BATCH_PROC --> DLQ_BATCH
    BATCH_PROC --> GATEWAY_SHARED_SERVICE
    BATCH_PROC --> ROUTER_BATCH
    ROUTER_BATCH --> QUEUE_BATCH
    QUEUE_BATCH --> FMT_A_BATCH
    QUEUE_BATCH --> FMT_B_BATCH
    QUEUE_BATCH --> FMT_C_BATCH
    
    %% Styling
    classDef sync fill:#3498db,stroke:#2980b9,stroke-width:3px,color:#fff
    classDef async fill:#2ecc71,stroke:#27ae60,stroke-width:3px,color:#fff
    classDef processor fill:#9b59b6,stroke:#8e44ad,stroke-width:2px,color:#fff
    classDef critical fill:#e67e22,stroke:#d35400,stroke-width:3px,color:#fff
    classDef shared fill:#f39c12,stroke:#e67e22,stroke-width:2px,color:#fff
    classDef kafka fill:#ff9900,stroke:#cc6600,stroke-width:2px,color:#fff
    
    class REST_API,ROUTER_SYNC,FMT_A_SYNC,FMT_B_SYNC,FMT_C_SYNC,CONN_A_SYNC,CONN_B_SYNC,CONN_C_SYNC sync
    class BATCH_API,BATCH_PROC,KAFKA,ROUTER_BATCH,FMT_A_BATCH,FMT_B_BATCH,FMT_C_BATCH,CONN_A_BATCH,CONN_B_BATCH,CONN_C_BATCH,QUEUE_BATCH,DLQ_BATCH async
    class PROC_A,PROC_B,PROC_C,PROC_A_B,PROC_B_B,PROC_C_B processor
    class VAULT,VALIDATOR,MERCHANT_SOR,FRAUD,DB shared
    class KAFKA kafka
    class QUEUE_BATCH kafka

%% Use the same Mermaid diagram as provided by the user
```

---

## 10. Key Considerations
- Maintain **strict SLA adherence** for real-time transactions.  
- Ensure **idempotency and retry logic** for batch processing.  
- Monitor **Kafka partitions and consumer lag** for performance tuning.  
- Implement **end-to-end observability** across both synchronous and batch paths.  
- Plan for **scaling formatters and connectors** as transaction volume grows.

