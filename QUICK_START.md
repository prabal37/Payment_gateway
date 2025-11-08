# Payment Gateway - Quick Start (5 Minutes)

## Prerequisites (One-Time Setup)

```
✓ Java 17+    → https://www.oracle.com/java/technologies/downloads/
✓ Maven 3.8+  → https://maven.apache.org/download.cgi
✓ Node.js 16+ → https://nodejs.org/
✓ Docker      → https://www.docker.com/products/docker-desktop
```

**Verify installation**:
```bash
java -version
mvn -version
node --version
docker --version
```

---

## 6 Steps to Run Everything

### Step 1️⃣: Navigate to Project

```bash
cd /path/to/payment-gateway
```

---

### Step 2️⃣: Start Infrastructure (Terminal 1)

```bash
docker-compose up -d
```

**Wait 30 seconds** for services to initialize.

**Check status**:
```bash
docker-compose ps
```

Expected output:
```
payment-gateway-postgres   Up (healthy)
payment-gateway-zookeeper  Up
payment-gateway-kafka      Up
```

---

### Step 3️⃣: Build Project (Terminal 2)

```bash
mvn clean package -DskipTests
```

**Time**: 2-5 minutes

**Success indicator**:
```
BUILD SUCCESS
```

---

### Step 4️⃣: Start API Service (Terminal 2)

```bash
# Windows:
set DB_HOST=localhost & set DB_PORT=5432 & set DB_NAME=paymentgateway ^
  & set DB_USER=postgres & set DB_PASSWORD=postgres ^
  & set KAFKA_BROKERS=localhost:9092 & set JWT_SECRET=dev-secret

# macOS/Linux:
export DB_HOST=localhost DB_PORT=5432 DB_NAME=paymentgateway
export DB_USER=postgres DB_PASSWORD=postgres
export KAFKA_BROKERS=localhost:9092 JWT_SECRET=dev-secret

java -jar gateway-api/target/gateway-api-1.0.0.jar
```

**Success indicator** (wait 10 seconds):
```
Started PaymentGatewayApplication in XX.XXX seconds
```

---

### Step 5️⃣: Start Batch Service (Terminal 3)

```bash
# Windows:
set DB_HOST=localhost & set DB_PORT=5432 & set DB_NAME=paymentgateway ^
  & set DB_USER=postgres & set DB_PASSWORD=postgres ^
  & set KAFKA_BROKERS=localhost:9092

# macOS/Linux:
export DB_HOST=localhost DB_PORT=5432 DB_NAME=paymentgateway
export DB_USER=postgres DB_PASSWORD=postgres
export KAFKA_BROKERS=localhost:9092

java -jar gateway-batch/target/gateway-batch-1.0.0.jar
```

**Success indicator**:
```
Started BatchProcessorApplication in XX.XXX seconds
```

---

### Step 6️⃣: Start Frontend (Terminal 4)

```bash
cd merchant-portal
npm install
npm start
```

**Success indicator**:
```
Compiled successfully!
You can now view merchant-portal in the browser.
http://localhost:3000
```

---

## 🎯 Now You're Ready!

### Access Points

| What | Where | What You Can Do |
|------|-------|-----------------|
| **Merchant Portal** | http://localhost:3000 | Submit payments, upload batches, search transactions |
| **API Docs** | http://localhost:8080/actuator/health | Check if API is running |
| **Batch Status** | http://localhost:8081/actuator/health | Check if batch service is running |
| **Kafka UI** | http://localhost:8089 | Monitor messages flowing through Kafka |
| **Database** | localhost:5432 | Connect with psql or DB client |

---

## 🧪 Quick Test

### Test 1: Check if API is Running

```bash
curl http://localhost:8080/actuator/health
```

**Expected response**:
```json
{"status":"UP"}
```

---

### Test 2: Submit a Payment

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
    "description": "Test",
    "customer_email": "test@example.com"
  }'
```

**Expected response** (within 1 second):
```json
{
  "transaction_id": "TXN-...",
  "status": "APPROVED",
  "amount": 100.50,
  "fraud_score": 0.15
}
```

---

### Test 3: Try the Portal UI

1. Go to http://localhost:3000
2. Login with any email/password (demo mode)
3. Click "Virtual Terminal"
4. Fill in test card: `4111111111111111`
5. Click "Process Payment"
6. See result appear instantly!

---

## 🔧 Common Issues

### "Address already in use"
```bash
# Kill the process using the port
# Windows: netstat -ano | findstr :8080
# Mac/Linux: lsof -i :8080
# Then: kill -9 <PID>
```

### "Cannot connect to Docker daemon"
```bash
# Start Docker Desktop or Docker service
# Windows: Open Docker Desktop
# Mac: open -a Docker
# Linux: sudo systemctl start docker
```

### "Maven build fails"
```bash
# Clear cache and rebuild
mvn clean install -U -DskipTests
```

### "Port 5432 in use by PostgreSQL"
```bash
# Check if another PostgreSQL is running
docker-compose logs postgres
# Or stop existing postgres: docker stop <container-id>
```

---

## 📊 Terminal Layout

For best experience, arrange terminals like this:

```
┌─────────────────┬─────────────────┐
│  Terminal 1     │  Terminal 2     │
│  docker-compose │  mvn + API      │
│                 │                 │
├─────────────────┼─────────────────┤
│  Terminal 3     │  Terminal 4     │
│  Batch Service  │  npm start      │
│                 │  (Frontend)     │
└─────────────────┴─────────────────┘
```

---

## 🎨 What You Can Do Now

### In the Portal (http://localhost:3000)

**Dashboard Tab**:
- View transaction metrics
- See success rates
- Monitor real-time charts

**Virtual Terminal Tab**:
- Enter card details
- Submit payments
- See results instantly

**Batch Upload Tab**:
- Create a CSV file
- Drag & drop to upload
- Process 1000s of transactions

**Transactions Tab**:
- Search transaction history
- Filter by status
- View detailed transaction info

### Via API (http://localhost:8080)

```bash
# Submit payment
POST /api/v1/transactions

# Get transaction
GET /api/v1/transactions/{id}

# List transactions
GET /api/v1/transactions?merchant_id=MER001

# Check health
GET /actuator/health

# View metrics
GET /actuator/prometheus
```

### In Kafka UI (http://localhost:8089)

- View batch.transactions topic
- See messages flowing
- Monitor consumer groups
- Check message payloads

---

## 🛑 Stopping Everything

### Stop Services (Keep Data)

```bash
# Terminal 2 & 3: Press Ctrl+C
# Terminal 4: Press Ctrl+C

# Keep containers running (data persists)
# Services will be accessible when restarted
```

### Stop Services (Delete Data)

```bash
# Terminal 1:
docker-compose down

# Or complete reset:
docker-compose down -v
```

---

## 📚 Next Steps

Once everything works:

1. **Read Code**:
   - `gateway-api/src/main/java/.../TransactionController.java` - API endpoints
   - `merchant-portal/src/pages/VirtualTerminal.tsx` - Frontend code

2. **Test More**:
   - Invalid card: `1111111111111111`
   - High amount: `10000.00` (triggers fraud)
   - Batch upload: Create CSV and upload

3. **Monitor**:
   - Watch logs in terminals
   - Check Kafka UI for messages
   - Monitor PostgreSQL data

4. **Understand**:
   - Read `README.md` for architecture
   - Review `API_REFERENCE.md` for details
   - Check `IMPLEMENTATION_GUIDE.md` for production setup

---

## ⏱️ Expected Startup Times

| Component | Time | What It Does |
|-----------|------|-------------|
| Docker services | 30s | Start postgres, kafka, zookeeper |
| Maven build | 2-5m | Compile all code, download deps |
| API startup | 10s | Initialize spring boot, connect DB |
| Batch startup | 8s | Initialize spring boot, connect Kafka |
| Frontend npm | 5s | Compile react and start dev server |
| **Total** | **~8-10 minutes** | Everything ready to use |

---

## 🚀 Performance Tips

- **Use SSD**: Much faster builds
- **Increase Docker RAM**: Settings → Resources → 4GB+
- **First run slower**: Dependencies download (~300MB)
- **Subsequent runs faster**: Only 30-60s to restart

---

## 💡 Pro Tips

### Restarting After Changes

```bash
# After editing Java code:
# 1. Stop API (Ctrl+C in Terminal 2)
# 2. Rebuild: mvn clean package -pl gateway-api -DskipTests
# 3. Restart: java -jar gateway-api/target/gateway-api-1.0.0.jar

# After editing React code:
# Changes auto-reload in browser (Terminal 4 handles it)

# After database changes:
# 1. Edit V2__new_migration.sql in db/migration/
# 2. Restart API (flyway runs migration automatically)
```

### View Logs in Real-Time

```bash
# API logs
# (already visible in Terminal 2)

# Batch logs
# (already visible in Terminal 3)

# Docker logs
docker-compose logs -f postgres
docker-compose logs -f kafka

# Frontend logs
# (already visible in Terminal 4)
```

### Check What's Running

```bash
# All services
docker-compose ps

# Processes on ports
# Windows: netstat -ano | findstr :8080
# Mac/Linux: lsof -i :8080

# Java processes
jps

# Node processes
ps aux | grep node
```

---

## 🎓 Learning Resources

| What | Where |
|------|-------|
| API endpoints | `API_REFERENCE.md` |
| Architecture | `README.md` |
| Code structure | `FILE_INDEX.md` |
| Deployment | `IMPLEMENTATION_GUIDE.md` |
| Troubleshooting | `DEVELOPER_SETUP_GUIDE.md` |

---

## ❓ Still Having Issues?

### Checklist

- [ ] Java 17+ installed and in PATH
- [ ] Maven 3.8+ installed and in PATH
- [ ] Node.js installed and in PATH
- [ ] Docker Desktop running
- [ ] All 6 steps completed in order
- [ ] Services appear in `docker-compose ps`
- [ ] API responds to health check
- [ ] Portal loads at localhost:3000
- [ ] No error messages in any terminal

### If something doesn't work

1. **Check the logs** in the terminal where it failed
2. **Read the error message carefully** - usually very helpful
3. **Check file locations** - is everything in the right place?
4. **Try restarting** - stop and start the problematic service
5. **Check ports** - use netstat/lsof to see what's using ports
6. **Review DEVELOPER_SETUP_GUIDE.md** - detailed troubleshooting section

---

## 🎉 You're All Set!

Everything is ready to go. You now have a fully functional Payment Gateway running locally with:

✅ REST API (Port 8080)
✅ Batch Service (Port 8081)
✅ React Frontend (Port 3000)
✅ PostgreSQL Database
✅ Apache Kafka (30 partitions)
✅ Monitoring (Health, Metrics, Kafka UI)

**Happy coding! 🚀**
