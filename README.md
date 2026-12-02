
# CartNova Payment Service

Payment processing microservice for the CartNova e-commerce platform.

## Technology Stack

- Java 17
- Spring Boot 3.5
- Gradle
- JUnit 5
- Docker
- Amazon ECR
- Kubernetes (K3s)
- Helm
- Jenkins
- SonarQube
- Trivy

## Features

- Create payment transactions
- Retrieve all payments
- Retrieve payment by ID
- Find payments by order ID
- Update payment status
- Simulate successful and failed payments
- Refund successful payments
- Cancel initiated or processing payments
- Request validation
- Actuator health monitoring

## Application Configuration

| Property | Value |
|---|---|
| Service name | payment-service |
| Application port | 8082 |
| API base path | /api/payments |
| Health endpoint | /actuator/health |
| Java version | 17 |
| Build tool | Gradle |

## Payment Methods

- CREDIT_CARD
- DEBIT_CARD
- UPI
- NET_BANKING
- WALLET
- CASH_ON_DELIVERY

## Payment Statuses

- INITIATED
- PROCESSING
- SUCCESS
- FAILED
- REFUNDED
- CANCELLED

## API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | /api/payments | Create payment |
| GET | /api/payments | Get all payments |
| GET | /api/payments/{paymentId} | Get payment by ID |
| GET | /api/payments/order/{orderId} | Get payments by order |
| PATCH | /api/payments/{paymentId}/status | Update payment status |
| PATCH | /api/payments/{paymentId}/refund | Refund payment |
| PATCH | /api/payments/{paymentId}/cancel | Cancel payment |
| GET | /actuator/health | Application health |

## Create Payment Example

Request:

```json
{
  "orderId": "ORDER-001",
  "customerId": "CUSTOMER-001",
  "amount": 2998.00,
  "currency": "INR",
  "paymentMethod": "UPI"
}
```

Response:

```json
{
  "paymentId": "generated-payment-id",
  "orderId": "ORDER-001",
  "customerId": "CUSTOMER-001",
  "amount": 2998.00,
  "currency": "INR",
  "paymentMethod": "UPI",
  "status": "INITIATED"
}
```

## Update Payment Status Example

Endpoint:

`PATCH /api/payments/{paymentId}/status`

Request:

```json
{
  "status": "SUCCESS"
}
```

## Refund Payment

Endpoint:

`PATCH /api/payments/{paymentId}/refund`

Only successful payments can be refunded.

## Run Locally

Requirements:

- Java 17
- Gradle 8.x

Run tests:

```bash
gradle clean test
```

Build application:

```bash
gradle clean bootJar
```

Run application:

```bash
java -jar build/libs/payment-service-1.0.0.jar
```

Application URL:

`http://localhost:8082`

## Docker

Build image:

```bash
docker build -t cartnova-payment-service:latest .
```

Run container:

```bash
docker run -d \
  --name cartnova-payment-service \
  -p 8082:8082 \
  cartnova-payment-service:latest
```

## Health Check

```bash
curl http://localhost:8082/actuator/health
```

## Kubernetes Deployment

The service will be deployed through Jenkins using Helm.

Target namespace:

`dev`

Container port:

`8082`

## CI/CD Pipeline

Planned pipeline stages:

1. Source code checkout
2. Gradle build
3. JUnit 5 unit tests
4. SonarQube code analysis
5. Quality Gate validation
6. Trivy filesystem scan
7. Docker image build
8. Trivy image scan
9. Push image to Amazon ECR
10. Prepare Kubernetes access
11. Deploy using Helm
12. Verify Kubernetes rollout

## Important Note

This implementation is a demonstration payment service.

Payment processing and transaction references are simulated. It does not integrate with a real payment gateway or process actual financial transactions.

Payment records currently use in-memory storage. They are not persisted across application restarts.
