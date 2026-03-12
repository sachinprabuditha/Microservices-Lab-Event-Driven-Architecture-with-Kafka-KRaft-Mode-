# 🚀 Microservices Lab – Event-Driven Architecture with Kafka (KRaft Mode)

## Architecture Overview

```
Client (Postman)
       ↓
API Gateway (Port 8080)        ← Spring Cloud Gateway
       ↓
Order Service (Port 8081)      ← Publishes OrderCreated event
       ↓
  [order-topic] ← Kafka (Port 9092) – KRaft Mode (No ZooKeeper)
       ↓                  ↓
Inventory Service     Billing Service
(Port 8082)           (Port 8083)
Consumes Event &      Consumes Event &
Updates Stock         Generates Invoice
```

## Project Structure

```
kafka-microservices/
├── docker-compose.yml
├── Kafka-Microservices-Lab.postman_collection.json
├── api-gateway/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/lab/gateway/ApiGatewayApplication.java
│       └── resources/application.yml
├── order-service/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/java/com/lab/order/
│       ├── OrderServiceApplication.java
│       ├── controller/OrderController.java
│       ├── model/Order.java
│       └── config/KafkaProducerConfig.java
├── inventory-service/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/java/com/lab/inventory/
│       ├── InventoryServiceApplication.java
│       ├── consumer/InventoryConsumer.java
│       ├── model/Order.java
│       └── config/KafkaConsumerConfig.java
└── billing-service/
    ├── Dockerfile
    ├── pom.xml
    └── src/main/java/com/lab/billing/
        ├── BillingServiceApplication.java
        ├── consumer/BillingConsumer.java
        ├── model/Order.java
        └── config/KafkaConsumerConfig.java
```

---

## ⚙️ Prerequisites

- Docker Desktop (running)
- Java 17+
- Maven 3.9+
- Postman

---

## 🐳 Option A: Run Everything with Docker Compose

### Step 1 – Start all services
```bash
cd kafka-microservices
docker-compose up --build
```

### Step 2 – Verify all containers are running
```bash
docker ps
```
Expected containers: `kafka`, `api-gateway`, `order-service`, `inventory-service`, `billing-service`

### Step 3 – Test with Postman (see section below)

### Step 4 – View Logs
```bash
# All services
docker-compose logs -f

# Specific service
docker-compose logs -f order-service
docker-compose logs -f inventory-service
docker-compose logs -f billing-service
```

### Step 5 – Stop all services
```bash
docker-compose down -v
```

---

## 💻 Option B: Run Services Locally (Development Mode)

### Step 1 – Start Kafka Only
```bash
docker-compose up kafka
```
Wait until you see: `Kafka Server started`

### Step 2 – Run each service (separate terminals)

**Terminal 1 – Order Service:**
```bash
cd order-service
mvn spring-boot:run
```

**Terminal 2 – Inventory Service:**
```bash
cd inventory-service
mvn spring-boot:run
```

**Terminal 3 – Billing Service:**
```bash
cd billing-service
mvn spring-boot:run
```

**Terminal 4 – API Gateway:**
```bash
cd api-gateway
mvn spring-boot:run
```

---

## 📬 Testing with Postman

### Import Collection
1. Open Postman
2. Click **Import**
3. Select `Kafka-Microservices-Lab.postman_collection.json`

### Test Flow

#### 1. Check Health
```
GET http://localhost:8080/actuator/health
GET http://localhost:8080/orders/health
```

#### 2. Create an Order (via API Gateway)
```
POST http://localhost:8080/orders
Content-Type: application/json

{
  "orderId": "ORD-1001",
  "item": "Laptop",
  "quantity": 1
}
```

**Expected Response:**
```json
{
  "status": "Order Created & Event Published",
  "orderId": "ORD-1001",
  "item": "Laptop",
  "quantity": 1,
  "topic": "order-topic"
}
```

#### 3. Observe Logs

**Order Service logs:**
```
📦 Received Order: Order{orderId='ORD-1001', item='Laptop', quantity=1}
✅ Order event published to Kafka topic 'order-topic'
```

**Inventory Service logs:**
```
📥 [INVENTORY] Received OrderCreated Event: Order{orderId='ORD-1001', item='Laptop', quantity=1}
✅ [INVENTORY] Stock updated for 'Laptop': 50 → 49 units remaining
📊 [INVENTORY] Current Stock: {Laptop=49, Phone=100, Tablet=30}
```

**Billing Service logs:**
```
📥 [BILLING] Received OrderCreated Event: Order{orderId='ORD-1001', item='Laptop', quantity=1}
🧾 [BILLING] ========== INVOICE GENERATED ==========
   Invoice ID  : INV-A1B2C3D4
   Order ID    : ORD-1001
   Item        : Laptop
   Quantity    : 1
   Unit Price  : $999.99
   Subtotal    : $999.99
   Tax (10%)   : $100.00
   Grand Total : $1099.99
   Status      : INVOICE SENT TO CUSTOMER ✅
🧾 [BILLING] ==========================================
```

---

## 🔧 Kafka KRaft Configuration Explained

| Property | Value | Purpose |
|----------|-------|---------|
| `KAFKA_PROCESS_ROLES` | `broker,controller` | Single node acts as both broker and controller |
| `KAFKA_NODE_ID` | `1` | Unique ID for this Kafka node |
| `KAFKA_CONTROLLER_QUORUM_VOTERS` | `1@kafka:9093` | Controller quorum (nodeId@host:port) |
| `CLUSTER_ID` | `MkU3OEVBNTcwNTJENDM2Qk` | Pre-generated UUID for KRaft cluster |
| `KAFKA_LISTENERS` | `PLAINTEXT://0.0.0.0:9092` | Internal listener for clients |
| `KAFKA_ADVERTISED_LISTENERS` | `PLAINTEXT://localhost:9092` | Advertised address to clients |

> **Why KRaft?** KRaft mode eliminates the ZooKeeper dependency. Kafka manages its own metadata using the Raft consensus protocol, simplifying deployment and improving performance.

---

## 🧪 Additional Kafka CLI Commands

```bash
# List topics
docker exec kafka kafka-topics --bootstrap-server localhost:9092 --list

# Create topic manually
docker exec kafka kafka-topics --bootstrap-server localhost:9092 \
  --create --topic order-topic --partitions 3 --replication-factor 1

# Describe topic
docker exec kafka kafka-topics --bootstrap-server localhost:9092 \
  --describe --topic order-topic

# Consume messages from beginning
docker exec kafka kafka-console-consumer --bootstrap-server localhost:9092 \
  --topic order-topic --from-beginning

# List consumer groups
docker exec kafka kafka-consumer-groups --bootstrap-server localhost:9092 --list

# Check consumer group offsets
docker exec kafka kafka-consumer-groups --bootstrap-server localhost:9092 \
  --group inventory-group --describe
```

---

## 🏗️ Event Flow Explained

```
1. POST /orders → API Gateway (8080)
        ↓ routes to
2. Order Service (8081) → saves order in memory
        ↓ publishes to
3. Kafka topic: "order-topic" (KRaft, no ZooKeeper)
        ↓ consumed by (same time, different consumer groups)
4a. Inventory Service (consumer group: inventory-group)
    → Decrements stock for ordered item
4b. Billing Service (consumer group: billing-group)
    → Generates invoice with pricing + 10% tax
```

---

## 🛠️ Troubleshooting

| Issue | Solution |
|-------|----------|
| Kafka container not starting | Check `docker logs kafka` – may need to remove volume: `docker-compose down -v` |
| Services can't connect to Kafka | Ensure `SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka:9092` (Docker) or `localhost:9092` (local) |
| No messages consumed | Check consumer group: `kafka-consumer-groups --describe --group inventory-group` |
| Port already in use | Stop existing services or change ports in `application.properties` |

---

## 📚 Reference

- [GitHub Reference: seshangamage/Microservices-Architectural-Patterns](https://github.com/seshangamage/Microservices-Architectural-Patterns/tree/main/Kaffka-Exampl)
- [Spring Kafka Documentation](https://docs.spring.io/spring-kafka/docs/current/reference/html/)
- [Apache Kafka KRaft Mode](https://kafka.apache.org/documentation/#kraft)
- [Spring Cloud Gateway](https://spring.io/projects/spring-cloud-gateway)
