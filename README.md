# Demo Multiple Transaction Manager - Inventory Service

A Spring Boot demonstration application showcasing **ScalarDB distributed transaction management** with support for both standard distributed transactions and Two-Phase Commit (2PC) protocol.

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
{
  "id": 1,
  "productName": "Laptop",
  "stock": 10
}

# Get a product
GET http://localhost:8081/product/1

# Update a product
PUT http://localhost:8081/product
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
# 1. Create a product (transaction started)
POST http://localhost:8081/product-two-pc
Headers: ScalarDB-Transaction-ID: <transaction-id>
{
  "id": 2,
  "productName": "Tablet",
  "stock": 20
}

# 2. Prepare phase
GET http://localhost:8081/product-two-pc/prepare
Headers: ScalarDB-Transaction-ID: <transaction-id>

# 3. Validate phase
GET http://localhost:8081/product-two-pc/validate
Headers: ScalarDB-Transaction-ID: <transaction-id>

# 4. Commit phase
GET http://localhost:8081/product-two-pc/commit
Headers: ScalarDB-Transaction-ID: <transaction-id>

# Or rollback if needed
GET http://localhost:8081/product-two-pc/rollback
Headers: ScalarDB-Transaction-ID: <transaction-id>
```

### 2PC BFF (Orchestrated) Transactions

High-level operations that automatically orchestrate the 2PC protocol:

```bash
# Create a product (automatic 2PC orchestration)
POST http://localhost:8081/product-two-pc-bff
{
  "id": 3,
  "productName": "Smartphone",
  "stock": 30
}

# Similar endpoints for other operations:
# POST /product-two-pc-bff/upsert
# GET /product-two-pc-bff/{id}
# PUT /product-two-pc-bff
# DELETE /product-two-pc-bff/{id}
# GET /product-two-pc-bff/scan-all
# GET /product-two-pc-bff/scan-by-pk/{id}
```

### SQL Execution

Execute arbitrary SQL commands via ScalarDB SQL:

```bash
POST http://localhost:8081/sql
{
  "sqlCommand": "SELECT * FROM inventory.product WHERE id = 1"
}
```

## Transaction Management Patterns Explained

### Pattern 1: Standard Distributed Transactions

**Use Case:** Single-service operations that need distributed transaction guarantees.

**How it works:**
- Service starts transaction: `transaction = manager.start()`
- Execute operations within transaction
- Service commits: `transaction.commit()`

**Implementation:** `ProductService` + `ProductController`

### Pattern 2: Two-Phase Commit (2PC)

**Use Case:** Multiple microservices need to participate in the same transaction.

**How it works:**
1. Coordinator starts transaction and generates transaction ID
2. Each service joins transaction using: `transaction = manager.join(transactionId)`
3. Services perform operations but don't commit
4. Coordinator orchestrates: prepare → validate → commit (or rollback)

**Implementation:** `ProductTwoPCService` + `ProductTwoPCController`

**Key Concept:** Transaction ID is propagated via `ScalarDB-Transaction-ID` HTTP header.

### Pattern 3: 2PC BFF (Backend-for-Frontend)

**Use Case:** Simplify client integration by hiding 2PC complexity behind a single API call.

**How it works:**
1. BFF starts transaction: `transaction = manager.start()`
2. BFF propagates transaction ID to 2PC services via HTTP headers
3. BFF calls CRUD operations on 2PC services
4. BFF orchestrates prepare → validate → commit phases
5. BFF handles rollback on any failure

**Implementation:** `ProductTwoPCBffService` + `ProductTwoPCBffController`

## Response Format

All API endpoints return responses in the following format:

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

On error:

```json
{
  "success": false,
  "data": null,
  "message": "Error description",
  "errorCode": 9100
}
```

### Error Codes

- **9100**: Condition not satisfied (e.g., optimistic locking failure)
- **9200**: Unknown transaction status
- **9300**: General transaction error
- **9400**: Runtime exception
- **9500**: Unknown error

## Testing

Run all tests:

```bash
./gradlew test
```

Run a specific test:

```bash
./gradlew test --tests "com.example.demo_multiple_tm_inventory.DemoMultipleTmInventoryApplicationTests"
```

## Project Structure

```
src/main/java/com/example/demo_multiple_tm_inventory/
├── config/              # ScalarDB configuration beans
├── controller/          # REST API endpoints
├── service/             # Business logic and transaction management
├── repository/          # ScalarDB CRUD operations
├── model/               # Domain entities
├── dto/                 # Data transfer objects
├── mapper/              # DTO ↔ Model conversion
├── exception/           # Custom exceptions
└── util/                # Utility classes
```

## Configuration Files

- **application.properties**: Spring Boot configuration (server port, ScalarDB config file paths)
- **scalardb.properties**: ScalarDB cluster connection settings
- **scalardb_sql.properties**: ScalarDB SQL connection settings

## Development

### Adding a New Entity

1. Create model class with ScalarDB Key definition
2. Create DTO and mapper
3. Create repository with ScalarDB operations
4. Create three service variants:
   - Standard service (extends `DistributedTransactionManager`)
   - 2PC service (extends `BaseTwoPCService`)
   - BFF service (extends `BaseTwoPCBffService`)
5. Create corresponding controllers

### Key Design Patterns

- **Base Classes**: `BaseTwoPCService` and `BaseTwoPCBffService` provide reusable transaction management logic
- **Transaction ID Propagation**: Use `ScalarDB-Transaction-ID` header for distributed 2PC transactions
- **Mapper Pattern**: Separate DTOs from domain models for clean API contracts
- **Exception Handling**: Centralized error handling with specific error codes

## Troubleshooting

### Connection Issues

If you see connection errors, verify:
1. ScalarDB Cluster is running and accessible
2. Connection settings in `scalardb.properties` are correct
3. Credentials are valid

### Transaction Timeout

ScalarDB transactions have timeouts. For long-running operations, consider:
1. Breaking into smaller transactions
2. Increasing transaction timeout in ScalarDB configuration

### 2PC Transaction Not Found

This occurs when trying to resume a transaction that:
1. Has already been committed or rolled back
2. Has expired
3. Never existed

