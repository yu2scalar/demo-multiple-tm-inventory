# Demo Multiple Transaction Manager - Inventory Service

A Spring Boot demonstration application showcasing **ScalarDB distributed transaction management** with support for both standard distributed transactions and Two-Phase Commit (2PC) protocol.

## Table of Contents

- [Overview](#overview)
- [Technology Stack](#technology-stack)
- [Prerequisites](#prerequisites)
- [Getting Started](#getting-started)
- [Database Schema](#database-schema)
- [API Endpoints](#api-endpoints)
- [Transaction Management Patterns](#transaction-management-patterns)
- [Response Format](#response-format)
- [Testing](#testing)
- [Project Structure](#project-structure)
- [Configuration](#configuration)
- [Development Guide](#development-guide)
- [Troubleshooting](#troubleshooting)
- [Resources](#resources)

## Overview

This project demonstrates three different transaction management patterns using ScalarDB:

1. **Standard Distributed Transactions** - Single service transactions with automatic commit
2. **Two-Phase Commit (2PC)** - Distributed transactions with explicit prepare/validate/commit phases
3. **2PC Backend-for-Frontend (BFF)** - Orchestration layer coordinating multiple 2PC microservices

## Technology Stack

- **Java 17**
- **Spring Boot 3.5.6**
- **ScalarDB 3.16.1** - Distributed transaction management
- **ScalarDB SQL** - SQL interface to ScalarDB
- **Gradle** - Build tool
- **Lombok** - Reduce boilerplate code
- **SpringDoc OpenAPI** - API documentation

## Prerequisites

- JDK 17 or higher
- ScalarDB Cluster running at `inventory.ms.example.com`
- Gradle (wrapper included)

## Getting Started

### 1. Clone the Repository

```bash
git clone <repository-url>
cd demo-multiple-tm-inventory
```

### 2. Configure ScalarDB Connection

Edit `scalardb.properties` and `scalardb_sql.properties` to match your ScalarDB Cluster configuration:

```properties
# scalardb.properties
scalar.db.contact_points=indirect:inventory.ms.example.com
scalar.db.username=admin
scalar.db.password=admin
scalar.db.transaction_manager=cluster
scalar.db.cluster.auth.enabled=true
```

```properties
# scalardb_sql.properties
scalar.db.sql.connection_mode=cluster
scalar.db.sql.cluster_mode.contact_points=indirect:inventory.ms.example.com
scalar.db.sql.cluster_mode.username=admin
scalar.db.sql.cluster_mode.password=admin
scalar.db.cluster.auth.enabled=true
scalar.db.cluster.tls.enabled=false
```

### 3. Build the Project

```bash
./gradlew build
```

### 4. Run the Application

```bash
./gradlew bootRun
```

The application will start on **port 8081**.

### 5. Access API Documentation

Open your browser and navigate to:
```
http://localhost:8081/swagger-ui.html
```

## Database Schema

The application uses a `product` table in the `inventory` namespace:

```sql
CREATE NAMESPACE inventory;

CREATE TABLE inventory.product (
    id INT PRIMARY KEY,
    product_name TEXT,
    stock INT
);
```

## API Endpoints

### Standard Distributed Transactions

Basic CRUD operations with automatic transaction management:

```bash
# Create a product
POST http://localhost:8081/product
Content-Type: application/json

{
  "id": 1,
  "productName": "Laptop",
  "stock": 10
}

# Get a product
GET http://localhost:8081/product/1

# Update a product
PUT http://localhost:8081/product
Content-Type: application/json

{
  "id": 1,
  "productName": "Laptop Pro",
  "stock": 15
}

# Delete a product
DELETE http://localhost:8081/product/1

# Get all products
GET http://localhost:8081/product/scan-all

# Get products by partition key
GET http://localhost:8081/product/scan-by-pk/1
```

### Two-Phase Commit (2PC) Transactions

CRUD operations with explicit 2PC protocol phases:

```bash
# 1. Create a product (joins existing transaction)
POST http://localhost:8081/product-two-pc
Content-Type: application/json
ScalarDB-Transaction-ID: <transaction-id>

{
  "id": 2,
  "productName": "Tablet",
  "stock": 20
}

# 2. Prepare phase - locks resources
GET http://localhost:8081/product-two-pc/prepare
ScalarDB-Transaction-ID: <transaction-id>

# 3. Validate phase - verifies commit readiness
GET http://localhost:8081/product-two-pc/validate
ScalarDB-Transaction-ID: <transaction-id>

# 4. Commit phase - finalizes the transaction
GET http://localhost:8081/product-two-pc/commit
ScalarDB-Transaction-ID: <transaction-id>

# Or rollback if needed
GET http://localhost:8081/product-two-pc/rollback
ScalarDB-Transaction-ID: <transaction-id>
```

### 2PC BFF (Orchestrated) Transactions

High-level operations that automatically orchestrate the 2PC protocol:

```bash
# Create a product (automatic 2PC orchestration)
POST http://localhost:8081/product-two-pc-bff
Content-Type: application/json

{
  "id": 3,
  "productName": "Smartphone",
  "stock": 30
}

# Upsert a product
POST http://localhost:8081/product-two-pc-bff/upsert
Content-Type: application/json

{
  "id": 3,
  "productName": "Smartphone Pro",
  "stock": 35
}

# Get a product
GET http://localhost:8081/product-two-pc-bff/3

# Update a product
PUT http://localhost:8081/product-two-pc-bff
Content-Type: application/json

{
  "id": 3,
  "productName": "Smartphone Ultra",
  "stock": 40
}

# Delete a product
DELETE http://localhost:8081/product-two-pc-bff/3

# Get all products
GET http://localhost:8081/product-two-pc-bff/scan-all

# Get products by partition key
GET http://localhost:8081/product-two-pc-bff/scan-by-pk/3
```

### SQL Execution

Execute arbitrary SQL commands via ScalarDB SQL:

```bash
POST http://localhost:8081/sql
Content-Type: application/json

{
  "sqlCommand": "SELECT * FROM inventory.product WHERE id = 1"
}

# DML operations (INSERT, UPDATE, DELETE)
POST http://localhost:8081/sql
Content-Type: application/json

{
  "sqlCommand": "INSERT INTO inventory.product (id, product_name, stock) VALUES (4, 'Monitor', 25)"
}
```

## Transaction Management Patterns

### Pattern 1: Standard Distributed Transactions

**Use Case:** Single-service operations that need distributed transaction guarantees.

**How it works:**
- Service starts transaction: `transaction = manager.start()`
- Execute operations within transaction
- Service commits: `transaction.commit()`
- Rollback on exception

**Implementation:** `ProductService` + `ProductController`

**Example Flow:**
```
Client → ProductController → ProductService
                              ├─ start transaction
                              ├─ execute operation
                              └─ commit/rollback
```

### Pattern 2: Two-Phase Commit (2PC)

**Use Case:** Multiple microservices need to participate in the same transaction.

**How it works:**
1. External coordinator starts transaction and generates transaction ID
2. Each service joins transaction using: `transaction = manager.join(transactionId)`
3. Services perform operations but **do not commit**
4. Coordinator orchestrates: prepare → validate → commit (or rollback)

**Implementation:** `ProductTwoPCService` + `ProductTwoPCController`

**Key Concept:** Transaction ID is propagated via `ScalarDB-Transaction-ID` HTTP header.

**Example Flow:**
```
External Coordinator
  ├─ POST /service1/operation (header: transaction-id)
  ├─ POST /service2/operation (header: transaction-id)
  ├─ GET /service1/prepare (header: transaction-id)
  ├─ GET /service2/prepare (header: transaction-id)
  ├─ GET /service1/validate (header: transaction-id)
  ├─ GET /service2/validate (header: transaction-id)
  ├─ GET /service1/commit (header: transaction-id)
  └─ GET /service2/commit (header: transaction-id)
```

### Pattern 3: 2PC BFF (Backend-for-Frontend)

**Use Case:** Simplify client integration by hiding 2PC complexity behind a single API call.

**How it works:**
1. BFF starts transaction: `transaction = manager.start()`
2. BFF propagates transaction ID to 2PC services via HTTP headers
3. BFF calls CRUD operations on 2PC services
4. BFF orchestrates prepare → validate → commit phases
5. BFF handles rollback on any failure

**Implementation:** `ProductTwoPCBffService` + `ProductTwoPCBffController`

**Example Flow:**
```
Client → ProductTwoPCBffController → ProductTwoPCBffService
                                      ├─ start transaction (get tx-id)
                                      ├─ call service 1 (propagate tx-id)
                                      ├─ call service 2 (propagate tx-id)
                                      ├─ prepare phase
                                      ├─ validate phase
                                      └─ commit/rollback phase
```

## Response Format

All API endpoints return responses in the following format:

**Success Response:**
```json
{
  "success": true,
  "data": {
    "id": 1,
    "productName": "Laptop",
    "stock": 10
  },
  "message": "",
  "errorCode": null
}
```

**Error Response:**
```json
{
  "success": false,
  "data": null,
  "message": "Error description",
  "errorCode": 9100
}
```

### Error Codes

- **9100**: Condition not satisfied (e.g., optimistic locking failure, record already exists)
- **9200**: Unknown transaction status
- **9300**: General transaction error
- **9400**: Runtime exception
- **9500**: Unknown error

## Testing

Run all tests:

```bash
./gradlew test
```

Run a specific test class:

```bash
./gradlew test --tests "com.example.demo_multiple_tm_inventory.DemoMultipleTmInventoryApplicationTests"
```

Build without running tests:

```bash
./gradlew build -x test
```

## Project Structure

```
src/main/java/com/example/demo_multiple_tm_inventory/
├── config/
│   ├── ScalarDbConfig.java              # DistributedTransactionManager bean
│   ├── ScalarDbSqlConfig.java           # SqlSessionFactory bean
│   ├── ScalarDbTwoPCConfig.java         # TwoPhaseCommitTransactionManager bean
│   └── RestTemplateConfig.java          # RestTemplate bean for HTTP calls
├── controller/
│   ├── ProductController.java           # Standard transaction endpoints
│   ├── ProductTwoPCController.java      # 2PC endpoints
│   ├── ProductTwoPCBffController.java   # 2PC BFF endpoints
│   ├── BaseTwoPCController.java         # 2PC lifecycle endpoints
│   └── GenericSqlController.java        # SQL execution endpoint
├── service/
│   ├── ProductService.java              # Standard transaction service
│   ├── ProductTwoPCService.java         # 2PC service
│   ├── ProductTwoPCBffService.java      # 2PC BFF orchestration service
│   ├── BaseTwoPCService.java            # Abstract base for 2PC services
│   ├── BaseTwoPCBffService.java         # Abstract base for BFF services
│   └── GenericSqlService.java           # SQL execution service
├── repository/
│   ├── ProductRepository.java           # ScalarDB CRUD operations
│   └── ProductTwoPCRepository.java      # 2PC CRUD operations
├── model/
│   └── Product.java                     # Domain entity with ScalarDB keys
├── dto/
│   ├── ProductDto.java                  # Product data transfer object
│   ├── ApiResponse.java                 # Generic API response wrapper
│   ├── ResponseStatusDto.java           # Status response DTO
│   └── SqlCommandDto.java               # SQL command DTO
├── mapper/
│   └── ProductMapper.java               # DTO ↔ Model conversion
├── exception/
│   └── CustomException.java             # Custom exception with error codes
└── util/
    ├── ExecuteSqlUtil.java              # SQL execution utility
    └── GenericSqlUtil.java              # Generic SQL utility
```

## Configuration

### application.properties

```properties
spring.application.name=demo-multiple-tm-inventory
server.port=8081
scalardb.config.file=scalardb.properties
scalardb_sql.config.file=scalardb_sql.properties
```

### scalardb.properties

```properties
scalar.db.cluster.auth.enabled=true
scalar.db.contact_points=indirect:inventory.ms.example.com
scalar.db.password=admin
scalar.db.transaction_manager=cluster
scalar.db.username=admin
```

### scalardb_sql.properties

```properties
scalar.db.sql.cluster_mode.username=admin
scalar.db.cluster.tls.enabled=false
scalar.db.sql.connection_mode=cluster
scalar.db.sql.cluster_mode.contact_points=indirect:inventory.ms.example.com
scalar.db.sql.cluster_mode.password=admin
scalar.db.cluster.auth.enabled=true
```

## Development Guide

### Adding a New Entity

To add a new entity (e.g., "Order"), follow these steps:

1. **Create Model** (`model/Order.java`)
   ```java
   @Data
   @Builder
   @NoArgsConstructor
   @AllArgsConstructor
   public class Order {
       public static final String NAMESPACE = "inventory";
       public static final String TABLE = "order";
       public static final String ORDER_ID = "order_id";

       private Integer orderId;
       private String customerName;

       public Key getPartitionKey() {
           return Key.newBuilder().addInt(ORDER_ID, getOrderId()).build();
       }
   }
   ```

2. **Create DTO** (`dto/OrderDto.java`)
   ```java
   @Data
   @Builder
   public class OrderDto {
       private Integer orderId;
       private String customerName;
   }
   ```

3. **Create Mapper** (`mapper/OrderMapper.java`)
   ```java
   public class OrderMapper {
       public static Order mapToOrder(OrderDto dto) { ... }
       public static OrderDto mapToOrderDto(Order order) { ... }
   }
   ```

4. **Create Repository** (`repository/OrderRepository.java` and `OrderTwoPCRepository.java`)

5. **Create Services:**
   - `OrderService` - Standard transactions
   - `OrderTwoPCService extends BaseTwoPCService` - 2PC participant
   - `OrderTwoPCBffService extends BaseTwoPCBffService` - 2PC coordinator

6. **Create Controllers:**
   - `OrderController`
   - `OrderTwoPCController`
   - `OrderTwoPCBffController`

### Key Design Patterns

- **Base Classes**: `BaseTwoPCService` and `BaseTwoPCBffService` provide reusable transaction management logic
- **Transaction ID Propagation**: Use `ScalarDB-Transaction-ID` header for distributed 2PC transactions
- **Mapper Pattern**: Separate DTOs from domain models for clean API contracts
- **Exception Handling**: Centralized error handling with specific error codes in `determineErrorCode()` methods

### Best Practices

1. **Always use try-catch blocks** with transaction rollback in catch clause
2. **Propagate transaction IDs** via headers in 2PC scenarios
3. **Use DTOs** for API layer, Models for persistence layer
4. **Extend base classes** (`BaseTwoPCService`, `BaseTwoPCBffService`) to inherit common functionality
5. **Return `ApiResponse<T>`** wrapper for consistent API responses

## Troubleshooting

### Connection Issues

If you see connection errors, verify:
1. ScalarDB Cluster is running and accessible at the configured endpoint
2. Connection settings in `scalardb.properties` and `scalardb_sql.properties` are correct
3. Username and password credentials are valid
4. Network connectivity to ScalarDB Cluster (check firewall, VPN, etc.)

### Transaction Timeout

ScalarDB transactions have timeouts. For long-running operations, consider:
1. Breaking into smaller transactions
2. Increasing transaction timeout in ScalarDB configuration
3. Optimizing database operations

### 2PC Transaction Not Found

This occurs when trying to resume a transaction that:
1. Has already been committed or rolled back
2. Has expired due to timeout
3. Never existed (incorrect transaction ID)

**Solution:** Ensure transaction IDs are correctly propagated and transactions are not timing out.

### Port Already in Use

If port 8081 is already in use:
```bash
# Change port in application.properties
server.port=8082

# Or set via command line
./gradlew bootRun --args='--server.port=8082'
```

### Build Failures

Clean and rebuild:
```bash
./gradlew clean build
```

Check Java version:
```bash
java -version
# Should be Java 17 or higher
```
