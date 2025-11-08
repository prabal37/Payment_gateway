# Payment Gateway - Developer Setup Guide

Complete step-by-step instructions to run the Payment Gateway on your development machine.

---

## Prerequisites Check

### 1. Install Java 17

**Windows**:
```bash
# Download from https://www.oracle.com/java/technologies/downloads/#java17
# Or use Chocolatey:
choco install openjdk17
```

**macOS**:
```bash
# Using Homebrew:
brew install openjdk@17
```

**Linux (Ubuntu/Debian)**:
```bash
sudo apt-get update
sudo apt-get install openjdk-17-jdk
```

**Verify**:
```bash
java -version
# Should show: openjdk version "17.x.x"
```

---

### 2. Install Maven 3.8+

**Windows**:
```bash
# Download from https://maven.apache.org/download.cgi
# Add to PATH environment variable
# Or use Chocolatey:
choco install maven
```

**macOS**:
```bash
brew install maven
```

**Linux**:
```bash
sudo apt-get install maven
```

**Verify**:
```bash
mvn -version
# Should show: Apache Maven 3.8.x
```

---

### 3. Install Node.js 16+ (for Frontend)

**Windows/macOS/Linux**:
```bash
# Download from https://nodejs.org/
# Or use package manager:

# macOS
brew install node

# Linux (Ubuntu)
sudo apt-get install nodejs npm

# Windows (Chocolatey)
choco install nodejs
```

**Verify**:
```bash
node --version
npm --version
```

---

### 4. Install Docker & Docker Compose

**Docker Desktop** (Recommended for Windows/macOS):
- Download from: https://www.docker.com/products/docker-desktop
- Includes Docker and Docker Compose

**Linux**:
```bash
# Ubuntu
sudo apt-get install docker.io docker-compose

# Start Docker service
sudo systemctl start docker
```

**Verify**:
```bash
docker --version
docker-compose --version
```

---

### 5. Install Git (Optional but Recommended)

**Windows**:
```bash
choco install git
# Or download from https://git-scm.com/
```

**macOS**:
```bash
brew install git
```

**Linux**:
```bash
sudo apt-get install git
```

---

## Step-by-Step Setup

### Step 1: Extract/Clone the Project

If you have a ZIP file:
```bash
# Windows
tar -xf payment-gateway.zip
cd payment-gateway

# Or manually extract the ZIP file
```

If using Git:
```bash
git clone <repository-url>
cd payment-gateway
```

---

### Step 2: Start Infrastructure (PostgreSQL, Kafka, Zookeeper)

**Terminal 1** - Start all services:
```bash
docker-compose up -d
```

This will start:
- PostgreSQL (port 5432)
- Zookeeper (port 2181)
- Kafka (port 9092)
- Kafka UI (port 8089)

**Verify services are running**:
```bash
docker-compose ps

# Output should show:
# NAME                      STATUS
# payment-gateway-postgres  Up (healthy)
# payment-gateway-zookeeper Up
# payment-gateway-kafka     Up
```

**Access Kafka UI** (to monitor messages):
```
http://localhost:8089
```

---

### Step 3: Build Backend Services

**Terminal 2** - Build the entire project:
```bash
cd /path/to/payment-gateway

# Full build with all modules
mvn clean package -DskipTests

# This will:
# 1. Compile all modules (gateway-shared, gateway-api, gateway-batch, etc.)
# 2. Run unit tests (if you remove -DskipTests)
# 3. Package JAR files
# 4. Total time: 2-5 minutes (first run longer due to dependency downloads)
```

**Verify build success**:
```bash
# Check for JAR files
ls -la gateway-api/target/gateway-api-1.0.0.jar
ls -la gateway-batch/target/gateway-batch-1.0.0.jar

# Should exist and be >50MB each
```

---

### Step 4: Start API Service (Port 8080)

**Terminal 2** (after build completes):

**Windows**:
```bash
set DB_HOST=localhost
set DB_PORT=5432
set DB_NAME=paymentgateway
set DB_USER=postgres
set DB_PASSWORD=postgres
set KAFKA_BROKERS=localhost:9092
set JWT_SECRET=dev-secret-key-12345
set ADMIN_PASSWORD=admin123

java -jar gateway-api/target/gateway-api-1.0.0.jar
```

**macOS/Linux**:
```bash
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=paymentgateway
export DB_USER=postgres
export DB_PASSWORD=postgres
export KAFKA_BROKERS=localhost:9092
export JWT_SECRET=dev-secret-key-12345
export ADMIN_PASSWORD=admin123

java -jar gateway-api/target/gateway-api-1.0.0.jar
```

**Wait for startup** (watch for):
```
Started PaymentGatewayApplication in 15.234 seconds
```

**Verify API is running**:
```bash
# In another terminal
curl http://localhost:8080/actuator/health

# Should return:
# {"status":"UP","components":{"db":{"status":"UP"},"kafka":{"status":"UP"}}}
```

---

### Step 5: Start Batch Service (Port 8081)

**Terminal 3** - In new terminal:

**Windows**:
```bash
set DB_HOST=localhost
set DB_PORT=5432
set DB_NAME=paymentgateway
set DB_USER=postgres
set DB_PASSWORD=postgres
set KAFKA_BROKERS=localhost:9092

java -jar gateway-batch/target/gateway-batch-1.0.0.jar
```

**macOS/Linux**:
```bash
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=paymentgateway
export DB_USER=postgres
export DB_PASSWORD=postgres
export KAFKA_BROKERS=localhost:9092

java -jar gateway-batch/target/gateway-batch-1.0.0.jar
```

**Wait for startup** (watch for):
```
Started BatchProcessorApplication in 12.567 seconds
```

**Verify Batch service is running**:
```bash
curl http://localhost:8081/actuator/health
```

---

### Step 6: Start Frontend (React Portal)

**Terminal 4** - In new terminal:

```bash
cd merchant-portal

# First time only - install dependencies
npm install

# Start development server
npm start
```

**Wait for startup** (watch for):
```
Compiled successfully!
You can now view merchant-portal in the browser.
http://localhost:3000
```

---

## Access the System

Once all services are running, you can access:

| Service | URL | Purpose |
|---------|-----|---------|
| **Merchant Portal** | http://localhost:3000 | Web UI for merchants |
| **API Health** | http://localhost:8080/actuator/health | API status |
| **Batch Health** | http://localhost:8081/actuator/health | Batch service status |
| **API Metrics** | http://localhost:8080/actuator/prometheus | Prometheus metrics |
| **Batch Metrics** | http://localhost:8081/actuator/prometheus | Batch metrics |
| **Kafka UI** | http://localhost:8089 | Kafka monitoring |
| **PostgreSQL** | localhost:5432 | Database |

---

## Login to Portal

The portal at http://localhost:3000 has a demo login:

```
Email: demo@merchant.com
Password: demo123
```

(Any email/password works in dev mode)

---

## Testing the API

### Test Payment Transaction

**Option 1: Using cURL**

```bash
curl -X POST http://localhost:8080/api/v1/transactions \
  -H "Content-Type: application/json" \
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

**Option 2: Using Python**

```python
import requests

url = 'http://localhost:8080/api/v1/transactions'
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

response = requests.post(url, json=payload)
print(response.json())
```

**Expected Response**:
```json
{
  "transaction_id": "TXN-1699000123456-abc12345",
  "status": "APPROVED",
  "amount": 100.50,
  "currency": "USD",
  "processor_name": "FirstData",
  "fraud_score": 0.15,
  "is_fraud": false
}
```

### Test Batch Upload

**Create a CSV file** (`transactions.csv`):
```csv
card_number,expiry_month,expiry_year,cvv,cardholder_name,amount,currency,description,customer_email
4111111111111111,12,2025,123,John Doe,100.00,USD,Purchase,john@example.com
5555555555554444,06,2026,456,Jane Smith,50.50,USD,Refund,jane@example.com
```

**Upload the batch**:
```bash
curl -X POST http://localhost:8081/api/v1/batch/upload \
  -F "file=@transactions.csv" \
  -F "merchant_id=MER001"
```

**Expected Response**:
```json
{
  "batch_id": "BATCH-1699000123456-abc12345",
  "status": "ACCEPTED",
  "message": "Batch submitted for processing"
}
```

---

## Troubleshooting

### Issue: Port Already in Use

**Problem**: `Address already in use` or `Bind Exception`

**Solution**:
```bash
# Find process using port (Windows)
netstat -ano | findstr :8080

# Find process using port (macOS/Linux)
lsof -i :8080

# Kill process by ID (Windows)
taskkill /PID <PID> /F

# Kill process (macOS/Linux)
kill -9 <PID>
```

Or change the port:
```bash
# Add to environment variables
export SERVER_PORT=9080
java -jar gateway-api/target/gateway-api-1.0.0.jar
```

---

### Issue: Database Connection Failed

**Problem**: `Failed to initialize datasource`

**Verify Docker containers are running**:
```bash
docker-compose ps

# If not running, start them
docker-compose up -d
```

**Check PostgreSQL logs**:
```bash
docker-compose logs postgres

# Try connecting directly
docker exec -it payment-gateway-postgres psql -U postgres -c "SELECT 1"
```

**Reset database** (if needed):
```bash
docker-compose down -v
docker-compose up -d
```

---

### Issue: Kafka Connection Failed

**Problem**: `Failed to connect to Kafka broker`

**Verify Kafka is running**:
```bash
docker-compose ps

# Check Kafka logs
docker-compose logs kafka
```

**Test Kafka connection**:
```bash
docker-compose exec kafka kafka-broker-api-versions --bootstrap-server localhost:9092
```

---

### Issue: Frontend Won't Start

**Problem**: `npm start` fails or won't compile

**Solution**:
```bash
cd merchant-portal

# Clear cache
rm -rf node_modules package-lock.json

# Reinstall dependencies
npm install

# Try starting again
npm start
```

---

### Issue: Build Fails with Java Compilation Error

**Problem**: `COMPILATION ERROR` or `cannot find symbol`

**Solution**:
```bash
# Clean and rebuild
mvn clean
mvn compile
mvn package -DskipTests

# Or force update dependencies
mvn clean install -U -DskipTests
```

---

### Issue: Out of Memory (OOM) Error

**Problem**: Java process crashes with `OutOfMemoryError`

**Solution - Increase JVM Memory**:

**Windows**:
```bash
set _JAVA_OPTIONS=-Xmx2g
java -jar gateway-api/target/gateway-api-1.0.0.jar
```

**macOS/Linux**:
```bash
export _JAVA_OPTIONS=-Xmx2g
java -jar gateway-api/target/gateway-api-1.0.0.jar
```

---

## Database Access

### Connect to PostgreSQL

**Using psql** (if installed):
```bash
psql -h localhost -U postgres -d paymentgateway

# Password: postgres
```

**Using Docker**:
```bash
docker-compose exec postgres psql -U postgres -d paymentgateway
```

**Sample Queries**:
```sql
-- Check merchants
SELECT * FROM merchants;

-- Check transactions
SELECT id, transaction_id, amount, status FROM transactions LIMIT 10;

-- Check transaction count
SELECT COUNT(*) as total_transactions FROM transactions;

-- View audit logs
SELECT * FROM audit_logs ORDER BY created_at DESC LIMIT 10;
```

---

## Monitoring

### View Service Logs

**API Service Logs**:
```bash
# If still running in terminal, watch live output
# Or check Docker logs if running in container
docker logs payment-gateway-api
```

**Batch Service Logs**:
```bash
docker logs payment-gateway-batch
```

**Postgres Logs**:
```bash
docker logs payment-gateway-postgres
```

### View Metrics

**API Metrics**:
```bash
curl http://localhost:8080/actuator/metrics/transaction.processing.time
```

**Batch Metrics**:
```bash
curl http://localhost:8081/actuator/metrics/kafka.consumer.lag
```

### Monitor Kafka

Access Kafka UI at: http://localhost:8089
- View topics
- Monitor consumer groups
- Check message flow in real-time

---

## Development Workflow

### Making Changes

#### Backend Changes

1. **Edit Java file** (e.g., `gateway-api/src/main/java/.../TransactionController.java`)

2. **Rebuild the module**:
   ```bash
   mvn clean package -pl gateway-api -DskipTests
   ```

3. **Restart the service**:
   - Stop running service (Ctrl+C)
   - Start with: `java -jar gateway-api/target/gateway-api-1.0.0.jar`

#### Frontend Changes

1. **Edit React file** (e.g., `merchant-portal/src/pages/Dashboard.tsx`)

2. **Save the file**
   - React will automatically recompile
   - Browser will refresh automatically

#### Database Schema Changes

1. **Create migration file**:
   ```
   gateway-api/src/main/resources/db/migration/V2__add_new_column.sql
   ```

2. **Restart API service** (Flyway will run migration automatically)

---

## Useful Commands

### Docker Management

```bash
# Start all services
docker-compose up -d

# Stop all services
docker-compose down

# View logs for all services
docker-compose logs -f

# View logs for specific service
docker-compose logs -f postgres

# Stop services but keep data
docker-compose stop

# Resume services
docker-compose start

# Remove services and data
docker-compose down -v

# Rebuild images
docker-compose build
```

### Maven Commands

```bash
# Compile only
mvn compile

# Run tests
mvn test

# Package without tests
mvn package -DskipTests

# Clean build
mvn clean install

# Run specific module
mvn clean package -pl gateway-api -DskipTests

# Skip specific tests
mvn package -DskipTests -Dtest=!IntegrationTest

# Check dependencies
mvn dependency:tree
```

### Frontend Commands

```bash
# Install dependencies
npm install

# Start development server
npm start

# Build for production
npm run build

# Run tests
npm test

# Clear cache
npm cache clean --force
```

---

## Performance Tips

### For Better Local Development

1. **Use SSD**: Faster builds and Docker operations

2. **Increase Docker Resources**:
   - Docker Desktop Settings → Resources
   - Allocate at least 4GB RAM and 2 CPUs

3. **Increase JVM Memory**:
   ```bash
   export _JAVA_OPTIONS=-Xmx2g
   ```

4. **Skip Tests During Development**:
   ```bash
   mvn package -DskipTests
   ```

5. **Use Maven Daemon** (for faster builds):
   ```bash
   brew install mvndaemon
   mvnd package
   ```

---

## Production-Like Testing

### Test with Production Config

```bash
# Use production-like JVM settings
java -Xms512m -Xmx1024m -XX:+UseG1GC \
  -jar gateway-api/target/gateway-api-1.0.0.jar
```

### Load Testing

```bash
# Install ApacheBench
brew install httpd  # macOS
apt-get install apache2-utils  # Linux

# Simple load test
ab -n 100 -c 10 http://localhost:8080/actuator/health

# Test API endpoint
ab -n 100 -c 10 -T application/json \
  -p request.json \
  http://localhost:8080/api/v1/transactions
```

---

## Next Steps

Once everything is running:

1. ✅ **Review code**: Start with `README.md` and `API_REFERENCE.md`

2. ✅ **Test API**: Use curl/Python to submit test transactions

3. ✅ **Explore Portal**: Test Virtual Terminal, Batch Upload, Transaction Search

4. ✅ **Monitor**: Watch Kafka UI and logs in real-time

5. ✅ **Make changes**: Edit code and test locally

6. ✅ **Understand architecture**: Read through the Java services

---

## Cheat Sheet

```bash
# 1. Navigate to project
cd /path/to/payment-gateway

# 2. Start infrastructure (Terminal 1)
docker-compose up -d

# 3. Build (Terminal 2)
mvn clean package -DskipTests

# 4. Start API (Terminal 2, after build)
export DB_HOST=localhost DB_PORT=5432 DB_NAME=paymentgateway
export DB_USER=postgres DB_PASSWORD=postgres
export KAFKA_BROKERS=localhost:9092 JWT_SECRET=dev-secret
java -jar gateway-api/target/gateway-api-1.0.0.jar

# 5. Start Batch (Terminal 3)
export DB_HOST=localhost DB_PORT=5432 DB_NAME=paymentgateway
export DB_USER=postgres DB_PASSWORD=postgres
export KAFKA_BROKERS=localhost:9092
java -jar gateway-batch/target/gateway-batch-1.0.0.jar

# 6. Start Frontend (Terminal 4)
cd merchant-portal && npm install && npm start

# 7. Access
# Portal:   http://localhost:3000
# API:      http://localhost:8080
# Batch:    http://localhost:8081
# Kafka UI: http://localhost:8089
```

---

## Support

If you encounter issues:

1. Check logs in respective terminals
2. Verify all prerequisites are installed
3. Ensure all services in `docker-compose ps` show "Up"
4. Check ports are available (netstat/lsof)
5. Review TROUBLESHOOTING section above
6. Refer to API_REFERENCE.md for API details

---

**You're all set! Happy coding! 🚀**
