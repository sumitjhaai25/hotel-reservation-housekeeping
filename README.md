# Hotel Room Reservation and Housekeeping System

Single-hotel front-desk reservation and housekeeping operations application built with **MySQL**, **Spring Boot**, and **Angular**.

## Problem & Scope
- **Objective**: Replace paper logs and spreadsheets for room inventory, guest profiles, reservations, check-in/check-out tracking, and housekeeping readiness.
- **Target Users**: Front-desk staff, housekeeping coordinators, and hotel operations managers.
- **Excluded**: Online payment gateway, dynamic pricing, multi-property support, channel-manager integration, and authentication/security.

## Entity-Relationship Diagram

```mermaid
erDiagram
    ROOM_TYPE ||--o{ ROOM : "classifies"
    GUEST ||--o{ RESERVATION : "makes"
    ROOM ||--o{ RESERVATION : "booked_for"
    ROOM ||--o{ HOUSEKEEPING_TASK : "requires"
    RESERVATION ||--o| HOUSEKEEPING_TASK : "optional_checkout_link"

    ROOM_TYPE {
        BIGINT roomTypeId PK
        VARCHAR typeName UK
        VARCHAR description
        DECIMAL baseRate
        INT maxOccupancy
    }
    ROOM {
        BIGINT roomId PK
        VARCHAR roomNumber UK
        INT floor
        BIGINT roomTypeId FK
        VARCHAR roomStatus
        BOOLEAN active
    }
    GUEST {
        BIGINT guestId PK
        VARCHAR guestCode UK
        VARCHAR fullName
        VARCHAR phone
        VARCHAR email
        VARCHAR address
        VARCHAR identityType
        VARCHAR identityReference
    }
    RESERVATION {
        BIGINT reservationId PK
        VARCHAR reservationNumber UK
        BIGINT guestId FK
        BIGINT roomId FK
        DATE checkInDate
        DATE checkOutDate
        INT guestCount
        VARCHAR bookingStatus
        DECIMAL totalAmount
    }
    HOUSEKEEPING_TASK {
        BIGINT taskId PK
        BIGINT roomId FK
        BIGINT reservationId FK
        DATETIME taskDate
        VARCHAR taskType
        VARCHAR assignedTo
        VARCHAR taskStatus
        VARCHAR remarks
    }
```

## Setup Instructions

### 1. MySQL Database
Run [schema.sql](database/schema.sql) and [data.sql](database/data.sql):
```bash
mysql -u root -p < database/schema.sql
mysql -u root -p < database/data.sql
```

### 2. Spring Boot Backend
Configure `DB_USERNAME` and `DB_PASSWORD` (defaults to `root`/`root` in [application.properties](backend/src/main/resources/application.properties)):
```bash
cd backend
mvn test
mvn spring-boot:run
```
Backend runs on `http://localhost:8080`.

### 3. Angular Frontend
```bash
cd frontend
npm install
npm start
```
Frontend runs on `http://localhost:4200`.

## API Endpoint Summary

| Resource | Endpoints |
|---|---|
| **Room Types** | `GET /api/room-types`, `GET /api/room-types/{id}`, `POST /api/room-types`, `PUT /api/room-types/{id}`, `DELETE /api/room-types/{id}` |
| **Rooms** | `GET /api/rooms`, `GET /api/rooms/{id}`, `GET /api/rooms/availability?from=YYYY-MM-DD&to=YYYY-MM-DD`, `POST /api/rooms`, `PUT /api/rooms/{id}`, `DELETE /api/rooms/{id}` |
| **Guests** | `GET /api/guests`, `GET /api/guests?search={query}`, `GET /api/guests/{id}`, `POST /api/guests`, `PUT /api/guests/{id}`, `DELETE /api/guests/{id}` |
| **Reservations** | `GET /api/reservations`, `GET /api/reservations/{id}`, `POST /api/reservations`, `PUT /api/reservations/{id}`, `POST /api/reservations/{id}/check-in`, `POST /api/reservations/{id}/check-out`, `POST /api/reservations/{id}/cancel`, `DELETE /api/reservations/{id}` |
| **Housekeeping Tasks** | `GET /api/housekeeping-tasks`, `GET /api/housekeeping-tasks/{id}`, `POST /api/housekeeping-tasks`, `PUT /api/housekeeping-tasks/{id}`, `POST /api/housekeeping-tasks/{id}/complete`, `DELETE /api/housekeeping-tasks/{id}` |

## Postman Collection
Import [hotel_api.postman_collection.json](postman/hotel_api.postman_collection.json) into Postman to test CRUD, date-range availability, overlap rejection, check-in/check-out, and housekeeping completion.
