# Leave Application System REST API

A Spring Boot REST API for managing employees, leave applications, leave balances, approvals/rejections, cancellation, and audit history.

## Stack

- Java 21
- Spring Boot 3.5.16
- Spring Web
- Spring Data JPA / Hibernate
- Bean Validation
- H2 in-memory database
- Maven
- JUnit 5 + Mockito + AssertJ

Spring Boot's testing support includes JUnit Jupiter and AssertJ, and Spring's MockMvc support can be used for controller-level HTTP testing. This project keeps the core business-rule tests focused on the service layer. 

## Run the project

Prerequisites: Java 21 and Maven 3.9+.

```bash
mvn clean test
mvn spring-boot:run
```

The API starts on `http://localhost:8080`.

H2 console: `http://localhost:8080/h2-console`

Use JDBC URL `jdbc:h2:mem:leave_db`, username `sa`, and an empty password.

## API endpoints

### Employees

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/employees` | Create employee and default leave balances |
| GET | `/api/employees` | List employees |
| GET | `/api/employees/{id}` | Get one employee |
| PUT | `/api/employees/{id}` | Update employee |
| DELETE | `/api/employees/{id}` | Delete employee |
| GET | `/api/employees/{id}/leave-balance` | Get all leave balances |

New employees receive example annual balances: ANNUAL=20, SICK=10, CASUAL=7 days. In a production system these would normally come from configuration or HR policy.

### Leave

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/leaves/employees/{employeeId}` | Apply for leave |
| GET | `/api/leaves/employees/{employeeId}/history` | Leave history |
| GET | `/api/leaves/pending` | All pending requests |
| POST | `/api/leaves/{leaveId}/approve` | Manager approves |
| POST | `/api/leaves/{leaveId}/reject` | Manager rejects |
| POST | `/api/leaves/{leaveId}/cancel?employeeId={employeeId}` | Employee cancels pending leave |
| GET | `/api/leaves/{leaveId}/audit` | Audit trail |

## Example requests

### 1. Create employees

```http
POST /api/employees
Content-Type: application/json

{
  "name": "Alice",
  "email": "alice@example.com"
}
```

```http
POST /api/employees
Content-Type: application/json

{
  "name": "Manager Mike",
  "email": "mike@example.com"
}
```

### 2. Apply for leave

```http
POST /api/leaves/employees/1
Content-Type: application/json

{
  "leaveType": "ANNUAL",
  "startDate": "2026-08-20",
  "endDate": "2026-08-22",
  "reason": "Family trip"
}
```

The date count is inclusive, so Aug 20-22 is 3 leave days.

### 3. Approve

```http
POST /api/leaves/1/approve
Content-Type: application/json

{
  "managerId": 2
}
```

Approval decrements the employee's balance by the inclusive number of days.

### 4. Reject

```http
POST /api/leaves/1/reject
Content-Type: application/json

{
  "managerId": 2
}
```

### 5. Cancel

Only the requesting employee can cancel, and only while the request is `PENDING`.

```http
POST /api/leaves/1/cancel?employeeId=1
```

Cancellation does not consume or refund balance because pending requests never consume balance.

## Business rules

1. `startDate` cannot be after `endDate`.
2. `startDate` cannot be before today.
3. A new request is rejected when it overlaps an existing `APPROVED` or `PENDING` request for the same employee, regardless of leave type.
4. Requested inclusive days cannot exceed the current balance for that leave type.
5. Pending requests do not consume balance. Approval re-checks the balance before decrementing it, which prevents approval from driving a balance negative if conditions changed after application.
6. Only `PENDING` requests can be approved, rejected, or cancelled.
7. Only the employee who submitted the request can cancel it.
8. Every status transition creates an audit record: `APPLIED`, `APPROVED`, `REJECTED`, or `CANCELLED`.

## HTTP status codes

- `201 Created` for employee and leave creation.
- `200 OK` for reads and successful status changes.
- `204 No Content` for employee deletion.
- `400 Bad Request` for validation errors.
- `404 Not Found` when the employee or leave request does not exist.
- `409 Conflict` for business-rule violations such as overlap, insufficient balance, or invalid cancellation state.

## Design decisions

### Layering

Controllers handle HTTP concerns, services contain business rules and transactions, repositories handle persistence, and DTOs keep API payloads separate from JPA entities.

### Leave overlap

Two date ranges overlap when `existing.start <= requested.end` and `existing.end >= requested.start`. The repository query applies this rule only to `APPROVED` and `PENDING` requests, so `REJECTED` and `CANCELLED` requests do not block future applications.

### Balance model

`LeaveBalance` has a row per employee and leave type. A uniqueness constraint on `(employee_id, leave_type)` prevents duplicate balances for the same type.

### Audit trail

`LeaveAudit` stores the actor ID, resulting status, action, and timestamp separately from the main leave request. This keeps the history append-only at the application level.

### Authentication assumption

Authentication/authorization is deliberately outside this assignment's scope. The employee ID and manager ID are supplied by the caller. In a real system, Spring Security with JWT/session authentication should determine the acting user instead of trusting an ID in the request.

### Database assumption

H2 is used to keep setup simple. For production, PostgreSQL/MySQL plus Flyway/Liquibase migrations would be a better fit.

### Date assumption

Leave days are calendar days, inclusive of both start and end date. Weekends and public holidays are not excluded because no holiday calendar was specified.

## Suggested demo flow

1. `POST /api/employees` twice to create an employee and manager.
2. `GET /api/employees/1/leave-balance` and note the initial balances.
3. Submit a 3-day annual leave request.
4. Submit an overlapping request and show the `409` error.
5. Submit an over-balance request and show the `409` error.
6. Cancel a pending request and show that its status becomes `CANCELLED` and the balance was never decremented.
7. Submit a fresh request, approve it, and show the balance decreased by the inclusive number of days.
8. Call `/api/leaves/1/audit` to demonstrate the audit trail.
9. Run `mvn test` before submission.

## Tests included

`LeaveServiceTest` covers:

- overlap detection;
- leave-balance validation;
- start date in the past;
- start date after end date;
- cancellation of non-pending leave;
- preventing a different employee from cancelling the request.
