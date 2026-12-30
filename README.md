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
The backend reads setup configurations from [application.properties](backend/src/main/resources/application.properties) (or matching overrides supplied locally). Do not commit personal credentials to Git.

Configure database settings using the following setup configurations (`DB_USERNAME` defaults to `root`; `DB_PASSWORD` defaults to blank):
```properties
DB_URL=jdbc:mysql://localhost:3306/hotel_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
DB_USERNAME=root
DB_PASSWORD=your_mysql_password
CORS_ALLOWED_ORIGINS=http://localhost:4200
```
Then run tests and start the server:
```bash
cd backend
mvn test
mvn spring-boot:run
```
Backend runs on `http://localhost:8080`.

### 3. Weather, Insights & Notification Setup (Optional)
External integrations can be set using the same setup configurations. Leave notification values blank to disable email/SMS cleanly without errors.

#### A. Public Insights APIs (Weather, Holidays, Currency & Address Lookup)
No API keys are required. Override the default hotel location and currency if needed:
```properties
HOTEL_CITY=Bengaluru
HOTEL_LATITUDE=12.9716
HOTEL_LONGITUDE=77.5946
HOTEL_COUNTRY_CODE=IN
HOTEL_BASE_CURRENCY=INR
```

#### B. Email Notifications via Gmail SMTP
Works with any recipient email address using a **16-character Gmail App Password**:
1. Enable **2-Step Verification** in your Google Account (**Security**).
2. Go to **Google Account → Security → App passwords** and generate an app password for the app.
3. Add it to your local setup configurations (without spaces):
```properties
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=your.email@gmail.com
MAIL_PASSWORD=your_16_char_app_password
```
*(SMTP auth and STARTTLS are already enabled with 5-second timeouts in [application.properties](backend/src/main/resources/application.properties).)*

#### C. Optional Resend Email API & Twilio SMS Alerts
To use Resend (alternative email provider) or Twilio SMS housekeeping alerts alongside or instead of Gmail SMTP, add any of these keys to your setup configurations:
```properties
RESEND_API_KEY=
MAIL_FROM=Hotel Operations <onboarding@resend.dev>
TWILIO_ACCOUNT_SID=
TWILIO_AUTH_TOKEN=
TWILIO_FROM_NUMBER=
HOUSEKEEPING_ALERT_PHONE=
```

### 4. Angular Frontend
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
| **External Integrations** | `GET /api/integrations/status`, `GET /api/integrations/weather?lat=&lon=&city=`, `GET /api/integrations/holidays?year=&countryCode=&upcomingOnly=true`, `GET /api/integrations/currency?base=&symbols=`, `GET /api/integrations/addresses?q={query}` |

## Postman Collection
Import [hotel_api.postman_collection.json](postman/hotel_api.postman_collection.json) into Postman to test CRUD, date-range availability, overlap rejection, check-in/check-out, and housekeeping completion.
