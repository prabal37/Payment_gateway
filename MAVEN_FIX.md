# Maven Build Fix

## Problem
```
[ERROR] Could not find artifact junit:junit:jar:5.9.3 in central
```

## Solution

The issue has been **FIXED** in the pom.xml file. The problematic JUnit dependency reference has been removed.

### What was wrong:
The parent `pom.xml` had an incorrect property definition. Spring Boot Test already includes JUnit 5 (jupiter), so we don't need to manually specify it.

### What was fixed:
Removed the line:
```xml
<junit.version>5.9.3</junit.version>
```

## How to rebuild

### Step 1: Clean Maven cache
```bash
mvn clean
```

### Step 2: Rebuild the project
```bash
mvn package -DskipTests
```

### Expected output:
```
[INFO] BUILD SUCCESS
[INFO] Total time: XX.XXX s
```

## If you still encounter issues

Try these commands in order:

### Option 1: Force update dependencies
```bash
mvn clean install -U -DskipTests
```

### Option 2: Clear local Maven cache
```bash
# Windows
rmdir /s %USERPROFILE%\.m2\repository

# macOS/Linux
rm -rf ~/.m2/repository
```

Then rebuild:
```bash
mvn clean package -DskipTests
```

### Option 3: Use Maven offline mode (if you have internet issues)
```bash
mvn -o clean package -DskipTests
```

## Verification

After successful build, you should see:
```
[INFO] Reactor Summary for Payment Gateway 1.0.0:
[INFO] Payment Gateway .................................... SUCCESS
[INFO] Payment Gateway - Shared Services .................. SUCCESS
[INFO] Payment Gateway - Formatters ....................... SUCCESS
[INFO] Payment Gateway - Connectors ....................... SUCCESS
[INFO] Payment Gateway - REST API Service ................. SUCCESS
[INFO] Payment Gateway - Batch Processing Service ......... SUCCESS
[INFO] BUILD SUCCESS
```

And JAR files should be created:
```
gateway-api/target/gateway-api-1.0.0.jar
gateway-batch/target/gateway-batch-1.0.0.jar
gateway-shared/target/gateway-shared-1.0.0.jar
```

## Next Steps

Once build is successful:

```bash
# 1. Start infrastructure
docker-compose up -d

# 2. Start API service
export DB_HOST=localhost DB_PORT=5432 DB_NAME=paymentgateway
export DB_USER=postgres DB_PASSWORD=postgres KAFKA_BROKERS=localhost:9092
java -jar gateway-api/target/gateway-api-1.0.0.jar

# 3. (In new terminal) Start batch service
export DB_HOST=localhost DB_PORT=5432 DB_NAME=paymentgateway
export DB_USER=postgres DB_PASSWORD=postgres KAFKA_BROKERS=localhost:9092
java -jar gateway-batch/target/gateway-batch-1.0.0.jar

# 4. (In new terminal) Start frontend
cd merchant-portal && npm install && npm start
```

Access:
- Portal: http://localhost:3000
- API: http://localhost:8080
- Batch: http://localhost:8081
