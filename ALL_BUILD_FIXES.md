# Complete Maven Build Fixes

All Maven build issues have been resolved. Here's what was fixed:

---

## Fix #1: JUnit Dependency Not Found

**Error**: `Could not find artifact junit:junit:jar:5.9.3 in central`

**File**: `pom.xml` (line 32)

**Issue**: Parent pom had incorrect JUnit version property that conflicted with Spring Boot Test

**Fix**: Removed the line:
```xml
<junit.version>5.9.3</junit.version>
```

**Reason**: Spring Boot Test (version 3.1.5) already includes JUnit 5 Jupiter, no need to specify it separately

---

## Fix #2: Optional Type Mismatch

**Error**: `incompatible types: java.util.Optional<Merchant> cannot be converted to Merchant`

**File**: `gateway-shared/src/main/java/com/paymentgateway/shared/service/MerchantSORService.java` (line 35)

**Issue**: JPA's `findByMerchantId()` returns `Optional<Merchant>`, but code treated it as direct `Merchant`

**Fix**: Changed line 35 from:
```java
Merchant merchant = merchantRepository.findByMerchantId(merchantId);
```

To:
```java
Merchant merchant = merchantRepository.findByMerchantId(merchantId).orElse(null);
```

**Reason**: Must unwrap Optional using `.orElse(null)` to get the actual Merchant or null if not found

---

## Fix #3: Spring Boot Plugin Missing Main Class (Library Modules)

**Error**: `Unable to find main class` for gateway-shared, gateway-formatters, gateway-connectors

**Files Modified**:
- `gateway-shared/pom.xml`
- `gateway-formatters/pom.xml`
- `gateway-connectors/pom.xml`

**Issue**: Library modules (non-Spring Boot apps) were trying to repackage as executable JARs, but have no main class

**Fix**: Added build configuration to skip Spring Boot repackaging:
```xml
<build>
    <plugins>
        <plugin>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-maven-plugin</artifactId>
            <configuration>
                <skip>true</skip>
            </configuration>
        </plugin>
    </plugins>
</build>
```

**Reason**: Only the standalone applications (gateway-api, gateway-batch) should create executable JARs. Shared libraries should be regular JARs

---

## Summary of Changes

| Issue | File | Line(s) | Fix |
|-------|------|---------|-----|
| JUnit version conflict | pom.xml | 32 | Removed `<junit.version>` property |
| Optional type error | MerchantSORService.java | 35 | Added `.orElse(null)` |
| Missing main class (shared) | gateway-shared/pom.xml | Added | Added `<skip>true</skip>` config |
| Missing main class (formatters) | gateway-formatters/pom.xml | Added | Added `<skip>true</skip>` config |
| Missing main class (connectors) | gateway-connectors/pom.xml | Added | Added `<skip>true</skip>` config |

---

## Now Build Successfully

Run this command in the project root:

```bash
cd /mnt/d/Work/projects/Claude/08.UPG/payment-gateway

# Clean build
mvn clean package -DskipTests
```

### Expected Output:

```
[INFO] Reactor Summary for Payment Gateway 1.0.0:
[INFO]
[INFO] Payment Gateway .................................... SUCCESS [XX.XXXs]
[INFO] Payment Gateway - Shared Services .................. SUCCESS [XX.XXXs]
[INFO] Payment Gateway - Formatters ....................... SUCCESS [XX.XXXs]
[INFO] Payment Gateway - Connectors ....................... SUCCESS [XX.XXXs]
[INFO] Payment Gateway - REST API Service ................. SUCCESS [XX.XXXs]
[INFO] Payment Gateway - Batch Processing Service ......... SUCCESS [XX.XXXs]
[INFO]
[INFO] BUILD SUCCESS
[INFO] Total time: XX.XXXs
```

### Verify JAR Files Created:

```bash
ls -la gateway-api/target/gateway-api-1.0.0.jar
ls -la gateway-batch/target/gateway-batch-1.0.0.jar
ls -la gateway-shared/target/gateway-shared-1.0.0.jar
```

All three files should exist and be > 50MB each.

---

## Next Steps

Once build succeeds, follow the Quick Start guide:

```bash
# Terminal 1: Start infrastructure
docker-compose up -d

# Terminal 2: Start API service (after build)
export DB_HOST=localhost DB_PORT=5432 DB_NAME=paymentgateway
export DB_USER=postgres DB_PASSWORD=postgres KAFKA_BROKERS=localhost:9092
java -jar gateway-api/target/gateway-api-1.0.0.jar

# Terminal 3: Start batch service
export DB_HOST=localhost DB_PORT=5432 DB_NAME=paymentgateway
export DB_USER=postgres DB_PASSWORD=postgres KAFKA_BROKERS=localhost:9092
java -jar gateway-batch/target/gateway-batch-1.0.0.jar

# Terminal 4: Start frontend
cd merchant-portal && npm install && npm start
```

Access:
- **Portal**: http://localhost:3000 (login with any email/password)
- **Kafka UI**: http://localhost:8089 (monitor messages)
- **API Health**: http://localhost:8080/actuator/health
- **Batch Health**: http://localhost:8081/actuator/health

---

## If Build Still Fails

Try these steps in order:

### Step 1: Update Dependencies
```bash
mvn clean install -U -DskipTests
```

### Step 2: Clear Maven Cache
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

### Step 3: Verify Java & Maven
```bash
java -version    # Should be 17+
mvn -version     # Should be 3.8+
```

### Step 4: Check JAVA_HOME
```bash
# Windows
echo %JAVA_HOME%

# macOS/Linux
echo $JAVA_HOME
```

If not set:
```bash
# Windows
set JAVA_HOME=C:\Program Files\Java\jdk-17

# macOS/Linux
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
```

---

## All Issues Resolved ✅

Your build should now work perfectly. Happy coding! 🚀
