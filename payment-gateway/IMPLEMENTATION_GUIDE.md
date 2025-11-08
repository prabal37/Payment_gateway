# Implementation Guide - Payment Gateway System

## Overview

This guide provides step-by-step instructions for deploying and operating the Payment Gateway system in production.

## Table of Contents
1. [Pre-requisites](#prerequisites)
2. [Local Development Setup](#local-development-setup)
3. [Production Deployment](#production-deployment)
4. [Configuration](#configuration)
5. [Operational Procedures](#operational-procedures)
6. [Troubleshooting](#troubleshooting)

---

## Prerequisites

### Hardware Requirements
- **API Service**: 2 CPU cores, 1GB RAM (minimum)
- **Batch Service**: 4 CPU cores, 2GB RAM (minimum per instance)
- **PostgreSQL**: 4 CPU cores, 4GB RAM
- **Kafka Brokers**: 8 CPU cores, 8GB RAM (per broker, min 3 brokers)

### Software Requirements
- Java 17+
- Maven 3.8+
- Node.js 16+ (for frontend)
- Docker 20.10+ (for containerization)
- Kubernetes 1.24+ (for orchestration)
- PostgreSQL 13+
- Apache Kafka 3.0+

### Network Requirements
- Ports: 8080 (API), 8081 (Batch), 5432 (PostgreSQL), 9092 (Kafka), 2181 (Zookeeper)
- HTTPS/TLS for production communication
- VPN or private network for infrastructure

---

## Local Development Setup

### Step 1: Clone Repository
```bash
git clone <repository-url>
cd payment-gateway
```

### Step 2: Start Infrastructure (Docker Compose)
```bash
docker-compose up -d postgres kafka zookeeper kafka-ui
```

Wait for all services to be healthy:
```bash
docker-compose ps
```

### Step 3: Build Backend Services
```bash
mvn clean package -DskipTests
```

This builds:
- gateway-shared-1.0.0.jar
- gateway-api-1.0.0.jar
- gateway-batch-1.0.0.jar
- gateway-formatters-1.0.0.jar
- gateway-connectors-1.0.0.jar

### Step 4: Run Database Migrations
```bash
# Migrations run automatically on Spring Boot startup
# Or manually:
java -jar gateway-api/target/gateway-api-1.0.0.jar --spring.flyway.enabled=true
```

### Step 5: Start API Service
```bash
export DB_HOST=localhost DB_PORT=5432 DB_NAME=paymentgateway
export DB_USER=postgres DB_PASSWORD=postgres
export KAFKA_BROKERS=localhost:9092
export JWT_SECRET=dev-secret-key
export ADMIN_PASSWORD=admin123

java -jar gateway-api/target/gateway-api-1.0.0.jar
```

API available at: `http://localhost:8080`

### Step 6: Start Batch Service (New Terminal)
```bash
export DB_HOST=localhost DB_PORT=5432 DB_NAME=paymentgateway
export DB_USER=postgres DB_PASSWORD=postgres
export KAFKA_BROKERS=localhost:9092

java -jar gateway-batch/target/gateway-batch-1.0.0.jar
```

Batch service available at: `http://localhost:8081`

### Step 7: Build and Start Frontend
```bash
cd merchant-portal
npm install
npm start
```

Portal available at: `http://localhost:3000`

### Step 8: Verify Installation
```bash
# Check API health
curl http://localhost:8080/actuator/health

# Check Batch health
curl http://localhost:8081/actuator/health

# Check PostgreSQL
psql -h localhost -U postgres -d paymentgateway -c "SELECT * FROM merchants;"

# Check Kafka topics
docker exec payment-gateway-kafka kafka-topics --list --bootstrap-server localhost:9092
```

---

## Production Deployment

### Step 1: Kubernetes Cluster Setup

#### 1.1 Create Namespace
```bash
kubectl create namespace payment-gateway
```

#### 1.2 Create Secrets
```bash
# Database secrets
kubectl create secret generic db-secret \
  --from-literal=username=postgres \
  --from-literal=password=YOUR_SECURE_PASSWORD \
  -n payment-gateway

# Application secrets
kubectl create secret generic app-secret \
  --from-literal=jwt-secret=YOUR_JWT_SECRET_KEY \
  --from-literal=admin-password=YOUR_ADMIN_PASSWORD \
  -n payment-gateway
```

### Step 2: Deploy Database
```bash
kubectl apply -f kubernetes/postgres-deployment.yml
```

Wait for pod to be ready:
```bash
kubectl wait --for=condition=ready pod -l app=postgres -n payment-gateway --timeout=300s
```

### Step 3: Run Database Migrations
```bash
# Connect to PostgreSQL pod
kubectl exec -it -n payment-gateway pod/postgres-db-0 -- psql -U postgres -d paymentgateway < gateway-api/src/main/resources/db/migration/V1__init_schema.sql
```

### Step 4: Deploy Kafka
```bash
kubectl apply -f kubernetes/kafka-deployment.yml
```

Wait for Kafka brokers:
```bash
kubectl wait --for=condition=ready pod -l app=kafka -n payment-gateway --timeout=600s
```

Create Kafka topics:
```bash
# Get Kafka pod name
KAFKA_POD=$(kubectl get pod -n payment-gateway -l app=kafka -o jsonpath='{.items[0].metadata.name}')

# Create batch.transactions topic
kubectl exec -n payment-gateway $KAFKA_POD -- kafka-topics \
  --create \
  --topic batch.transactions \
  --partitions 30 \
  --replication-factor 3 \
  --bootstrap-server localhost:9092

# Create DLQ topic
kubectl exec -n payment-gateway $KAFKA_POD -- kafka-topics \
  --create \
  --topic batch.transactions.dlq \
  --partitions 3 \
  --replication-factor 3 \
  --bootstrap-server localhost:9092
```

### Step 5: Build Docker Images
```bash
# Tag and push to registry
docker build -f Dockerfile --build-arg JAR_FILE=gateway-api/target/gateway-api-1.0.0.jar -t YOUR_REGISTRY/payment-gateway/api:1.0.0 .
docker build -f Dockerfile --build-arg JAR_FILE=gateway-batch/target/gateway-batch-1.0.0.jar -t YOUR_REGISTRY/payment-gateway/batch:1.0.0 .

# Push to registry
docker push YOUR_REGISTRY/payment-gateway/api:1.0.0
docker push YOUR_REGISTRY/payment-gateway/batch:1.0.0
```

Update image references in Kubernetes manifests:
```bash
sed -i 's|payment-gateway/api:1.0.0|YOUR_REGISTRY/payment-gateway/api:1.0.0|g' kubernetes/payment-gateway-api-deployment.yml
sed -i 's|payment-gateway/batch:1.0.0|YOUR_REGISTRY/payment-gateway/batch:1.0.0|g' kubernetes/payment-gateway-batch-deployment.yml
```

### Step 6: Deploy API Service
```bash
kubectl apply -f kubernetes/payment-gateway-api-deployment.yml
```

Verify deployment:
```bash
kubectl get pods -n payment-gateway -l app=payment-gateway-api
kubectl logs -n payment-gateway -l app=payment-gateway-api
```

### Step 7: Deploy Batch Service
```bash
kubectl apply -f kubernetes/payment-gateway-batch-deployment.yml
```

Verify deployment:
```bash
kubectl get pods -n payment-gateway -l app=payment-gateway-batch
kubectl logs -n payment-gateway -l app=payment-gateway-batch
```

### Step 8: Set Up Ingress
```bash
cat <<EOF | kubectl apply -f -
apiVersion: networking.k8s.io/v1
kind: Ingress
metadata:
  name: payment-gateway-ingress
  namespace: payment-gateway
  annotations:
    cert-manager.io/cluster-issuer: "letsencrypt-prod"
spec:
  tls:
  - hosts:
    - api.paymentgateway.com
    secretName: api-tls
  rules:
  - host: api.paymentgateway.com
    http:
      paths:
      - path: /
        pathType: Prefix
        backend:
          service:
            name: payment-gateway-api-service
            port:
              number: 80
EOF
```

---

## Configuration

### Environment Variables

#### Database
```
DB_HOST=postgres-service
DB_PORT=5432
DB_NAME=paymentgateway
DB_USER=postgres
DB_PASSWORD=<secret>
```

#### Kafka
```
KAFKA_BROKERS=kafka-service:9092
```

#### Security
```
JWT_SECRET=<random-key>
ADMIN_PASSWORD=<secure-password>
```

#### JVM Options
```
JAVA_OPTS=-Xms1024m -Xmx2048m -XX:+UseG1GC -XX:MaxGCPauseMillis=200
```

### Application Properties

**API Service** (`application.yml`):
```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 20
  jpa:
    hibernate.ddl-auto: validate
  kafka:
    bootstrap-servers: ${KAFKA_BROKERS}
    producer.acks: all

app:
  sla:
    sync-transactions.p99-ms: 1500
```

**Batch Service** (`application.yml`):
```yaml
spring:
  kafka:
    consumer:
      group-id: batch-processor-group
      max-poll-records: 500
```

---

## Operational Procedures

### Monitoring

#### Check Service Health
```bash
# API Service
curl -s http://api-service:8080/actuator/health | jq .

# Batch Service
curl -s http://batch-service:8081/actuator/health | jq .
```

#### View Metrics
```bash
# Prometheus endpoint
curl http://api-service:8080/actuator/prometheus
```

#### Monitor Kafka
```bash
# Check consumer lag
kafka-consumer-groups --bootstrap-server kafka:9092 \
  --group batch-processor-group \
  --describe

# Check topics
kafka-topics --list --bootstrap-server kafka:9092
```

### Scaling

#### Scale API Service
```bash
kubectl scale deployment payment-gateway-api \
  --replicas=5 \
  -n payment-gateway
```

#### Scale Batch Service
```bash
kubectl scale deployment payment-gateway-batch \
  --replicas=20 \
  -n payment-gateway
```

### Backup and Recovery

#### Backup PostgreSQL
```bash
# Create backup
pg_dump -U postgres -d paymentgateway > backup.sql

# Or from Kubernetes
kubectl exec -n payment-gateway postgres-db-0 -- \
  pg_dump -U postgres paymentgateway > backup.sql
```

#### Restore from Backup
```bash
psql -U postgres -d paymentgateway < backup.sql
```

### Rollback Procedure

```bash
# Rollback to previous deployment
kubectl rollout undo deployment/payment-gateway-api -n payment-gateway

# Check rollout status
kubectl rollout status deployment/payment-gateway-api -n payment-gateway
```

---

## Troubleshooting

### API Service Not Starting

**Check logs:**
```bash
kubectl logs -n payment-gateway -l app=payment-gateway-api
```

**Common issues:**
1. Database connection: Check DB_HOST, DB_PORT, credentials
2. Kafka not available: Check KAFKA_BROKERS
3. Port already in use: Change SERVER_PORT

### Batch Processing Failures

**Check Dead Letter Queue:**
```bash
kafka-console-consumer --bootstrap-server kafka:9092 \
  --topic batch.transactions.dlq \
  --from-beginning
```

**Reprocess failed messages:**
```bash
# Check failed_batches table
select * from failed_batches where retry_count < 3;
```

### Performance Issues

**Check metrics:**
```bash
# API latency
curl http://api-service:8080/actuator/metrics/transaction.processing.time

# Kafka consumer lag
kafka-consumer-groups --bootstrap-server kafka:9092 \
  --group batch-processor-group \
  --describe
```

**Optimize:**
1. Increase connection pool size (DB_MAX_POOL_SIZE)
2. Increase Kafka consumer instances
3. Increase JVM heap (JAVA_OPTS)

### Database Connection Issues

```bash
# Test connection
psql -h $DB_HOST -U $DB_USER -d $DB_NAME -c "SELECT 1;"

# Check connection pool
curl http://api-service:8080/actuator/metrics/hikaricp.connections
```

---

## Production Checklist

Before going live:

- [ ] SSL/TLS certificates configured
- [ ] Payment processor credentials securely stored
- [ ] Database backups automated
- [ ] Monitoring and alerting configured
- [ ] Log aggregation set up
- [ ] Rate limiting configured per merchant
- [ ] Fraud thresholds configured
- [ ] SLA monitoring in place
- [ ] Disaster recovery plan documented
- [ ] Team trained on runbooks
- [ ] Security audit completed
- [ ] Load test executed
- [ ] Performance benchmarks met
