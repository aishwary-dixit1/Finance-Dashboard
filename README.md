# Finance Dashboard — Backend API

A production-grade Spring Boot backend for a Finance Dashboard with role-based access control, JWT authentication, MongoDB persistence, and aggregated analytics.

---

## Table of Contents

- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Setup Instructions](#setup-instructions)
- [API Documentation](#api-documentation)
- [Role Access Matrix](#role-access-matrix)
- [Database Schema](#database-schema)
- [Sample API Requests](#sample-api-requests)
- [Design Decisions & Assumptions](#design-decisions--assumptions)

---

## Tech Stack

| Layer        | Technology                              |
|--------------|-----------------------------------------|
| Language     | Java 17                                 |
| Framework    | Spring Boot 3.2                         |
| Security     | Spring Security + JWT (jjwt 0.12)       |
| Database     | MongoDB                                 |
| ORM          | Spring Data MongoDB                     |
| Validation   | Jakarta Validation (Hibernate Validator)|
| Build        | Maven                                   |
| API Docs     | SpringDoc OpenAPI (Swagger UI)          |
| Utilities    | Lombok                                  |

---

## Architecture

```
com.financeapp/
├── config/                  # Security + OpenAPI configuration
├── controller/              # REST controllers (thin — delegates to services)
├── dto/
│   ├── request/             # Inbound request payloads
│   └── response/            # Outbound response shapes
├── entity/                  # MongoDB document models
├── exception/               # Custom exceptions + global handler
├── repository/              # Spring Data MongoDB repositories
├── security/                # JWT service + filter + UserDetailsService
└── service/                 # Business logic
```

**Key principle:** Controllers never contain business logic. All logic lives in the service layer. DTOs strictly separate the API contract from domain models — entities are never exposed directly.

---

## Setup Instructions

### Prerequisites

- Java 17+
- Maven 3.8+
- MongoDB running on `localhost:27017`

### Steps

```bash
# 1. Clone the repo
git clone <repo-url>
cd finance-dashboard

# 2. Start MongoDB (if not already running)
mongod --dbpath /your/data/path

# 3. Build and run
mvn spring-boot:run
```

The server starts at `http://localhost:8080`.

Swagger UI is available at: `http://localhost:8080/swagger-ui.html`

### Environment / Configuration

All config lives in `src/main/resources/application.properties`. Key values:

```properties
spring.data.mongodb.uri=mongodb://localhost:27017/finance_dashboard
app.jwt.secret=<64-char hex string>
app.jwt.expiration-ms=86400000   # 24 hours
```

> **Production note:** Move sensitive values (JWT secret, DB URI) to environment variables or a secrets manager. Never commit them to source control.

### Seeding an Admin User

The application automatically seeds a default admin user into the database upon startup if one doesn't already exist. This is handled by the `DataInitializer` class.

**Default Admin Credentials:**
- **Email:** `admin@test.com`
- **Password:** `admin123`
- **Role:** `ADMIN`

You can use these credentials to log in at the `/api/auth/login` endpoint and receive your initial JWT token to start creating other users and records.

---

## API Documentation

### Base URL: `http://localhost:8080`

---

### Authentication — `/api/auth`

| Method | Endpoint          | Auth | Description          |
|--------|-------------------|------|----------------------|
| POST   | `/api/auth/login` | None | Login, receive JWT   |

---

### Users — `/api/users` *(Admin only)*

| Method | Endpoint                      | Description              |
|--------|-------------------------------|--------------------------|
| POST   | `/api/users`                  | Create a user            |
| GET    | `/api/users`                  | List all users           |
| GET    | `/api/users/{id}`             | Get user by ID           |
| PUT    | `/api/users/{id}`             | Update user              |
| PATCH  | `/api/users/{id}/activate`    | Activate user            |
| PATCH  | `/api/users/{id}/deactivate`  | Deactivate user          |
| DELETE | `/api/users/{id}`             | Delete user permanently  |

---

### Financial Records — `/api/records`

| Method | Endpoint             | Roles               | Description                        |
|--------|----------------------|---------------------|------------------------------------|
| POST   | `/api/records`       | ADMIN               | Create a record                    |
| GET    | `/api/records`       | ADMIN, ANALYST      | List records (filtered + paginated)|
| GET    | `/api/records/{id}`  | ADMIN, ANALYST      | Get record by ID                   |
| PUT    | `/api/records/{id}`  | ADMIN               | Update a record                    |
| DELETE | `/api/records/{id}`  | ADMIN               | Soft-delete a record               |

**Query Parameters for GET `/api/records`:**

| Parameter | Type        | Description                          |
|-----------|-------------|--------------------------------------|
| `type`    | `INCOME` \| `EXPENSE` | Filter by type            |
| `category`| String      | Filter by category                   |
| `from`    | `YYYY-MM-DD`| Start of date range                  |
| `to`      | `YYYY-MM-DD`| End of date range                    |
| `keyword` | String      | Search in description or category    |
| `page`    | int (0-based)| Page number (default: 0)            |
| `size`    | int         | Page size (default: 20)              |
| `sortBy`  | String      | Sort field (default: `date`)         |
| `sortDir` | `asc`\|`desc`| Sort direction (default: `desc`)   |

---

### Dashboard — `/api/dashboard`

| Method | Endpoint                  | Roles                     | Description               |
|--------|---------------------------|---------------------------|---------------------------|
| GET    | `/api/dashboard/summary`  | ADMIN, ANALYST, VIEWER    | Full dashboard summary    |

**Response shape:**
```json
{
  "totalIncome": 15000.00,
  "totalExpense": 8500.00,
  "netBalance": 6500.00,
  "categoryTotals": {
    "Salary": 15000.00,
    "Food": 2000.00,
    "Rent": 5000.00
  },
  "monthlySummary": [
    { "year": 2024, "month": 12, "totalIncome": 5000.00, "totalExpense": 3000.00, "net": 2000.00 }
  ],
  "recentTransactions": [ ... ]
}
```

---

## Role Access Matrix

| Endpoint Group        | VIEWER | ANALYST | ADMIN |
|-----------------------|--------|---------|-------|
| Login                 | ✅     | ✅      | ✅    |
| Dashboard Summary     | ✅     | ✅      | ✅    |
| View Records          | ❌     | ✅      | ✅    |
| Create Record         | ❌     | ❌      | ✅    |
| Update Record         | ❌     | ❌      | ✅    |
| Delete Record         | ❌     | ❌      | ✅    |
| User Management       | ❌     | ❌      | ✅    |

---

## Database Schema

### `users` collection

```json
{
  "_id": "ObjectId",
  "name": "string",
  "email": "string (unique, indexed)",
  "password": "string (BCrypt hashed)",
  "role": "VIEWER | ANALYST | ADMIN",
  "status": "ACTIVE | INACTIVE"
}
```

### `financial_records` collection

```json
{
  "_id": "ObjectId",
  "amount": "Decimal128",
  "type": "INCOME | EXPENSE",
  "category": "string (indexed)",
  "date": "Date (indexed)",
  "description": "string",
  "createdBy": "string (User _id reference)",
  "deleted": "boolean (soft delete flag)",
  "createdAt": "ISODate",
  "updatedAt": "ISODate"
}
```

**Indexes:**
- `users.email` — unique index (enforced by `@Indexed(unique = true)`)
- `financial_records.category` — for category filter queries
- `financial_records.date` — for date range queries and sorting

---

## Sample API Requests

### Login
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "admin@test.com", "password": "admin123"}'
```

### Create User (Admin)
```bash
curl -X POST http://localhost:8080/api/users \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Jane Analyst",
    "email": "jane@example.com",
    "password": "Analyst@1234",
    "role": "ANALYST"
  }'
```

### Create Financial Record
```bash
curl -X POST http://localhost:8080/api/records \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "amount": 5000.00,
    "type": "INCOME",
    "category": "Salary",
    "date": "2024-12-01",
    "description": "December salary"
  }'
```

### Get Records (filtered + paginated)
```bash
curl "http://localhost:8080/api/records?type=EXPENSE&category=Food&from=2024-11-01&to=2024-12-31&page=0&size=10" \
  -H "Authorization: Bearer <token>"
```

### Dashboard Summary
```bash
curl http://localhost:8080/api/dashboard/summary \
  -H "Authorization: Bearer <token>"
```

### Error Response Format
All errors return this shape:
```json
{
  "timestamp": "2024-12-15T10:30:00",
  "status": 403,
  "message": "You do not have permission to perform this action",
  "path": "/api/records"
}
```

---

## Design Decisions & Assumptions

### Stateless JWT Authentication
JWTs are stateless — no session stored server-side. The role is embedded in the token payload to avoid a DB lookup on every request. Token expiry is set to 24 hours (configurable).

### Soft Delete
Financial records are never hard-deleted. A `deleted: boolean` flag is set to `true`. All queries filter on `deleted: false`. This preserves audit history and allows recovery if needed.

### MongoDB Aggregation Pipelines for Dashboard
Dashboard analytics (`totalIncome`, `totalExpense`, `categoryTotals`, `monthlySummary`) use MongoDB's native aggregation pipeline via `MongoTemplate` rather than fetching all records into Java and computing in-memory. This is significantly more efficient at scale.

### Flexible Filtering (Combinatorial)
The records listing API supports any combination of `type`, `category`, `date range`, and `keyword`. The service layer dispatches to the appropriate repository method based on which filters are active.

### Role Enforcement
Roles are enforced at two levels:
1. Route level: `SecurityFilterChain` requires authentication for all non-public endpoints.
2. Method level: `@PreAuthorize("hasRole('ADMIN')")` on individual controller methods — this is more fine-grained and survives refactoring better than route-based rules alone.

### Assumptions
- One user per email address (enforced by a unique index).
- `createdBy` stores the user's MongoDB `_id` as a string reference. A `$lookup` join was intentionally avoided to keep the service simple; user details can be resolved client-side if needed.
- The `date` field on `FinancialRecord` is a `LocalDate` (no time component) — financial transactions are date-stamped, not timestamped.
- Monthly summary uses MongoDB's `$year`/`$month` operators on the stored date field, so timezone handling is MongoDB-server-local. For production, normalize all dates to UTC.
- No rate limiting is implemented. For production, add a filter or API gateway-level rate limiting.
