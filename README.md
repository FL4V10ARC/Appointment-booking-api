<div align="center">

# Appointment Booking API

**REST API for appointment scheduling, built for freelancers and small businesses**

JWT authentication · Role-based access control · Real business rules · Automated tests

![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)
![JWT](https://img.shields.io/badge/JWT-000000?style=for-the-badge&logo=jsonwebtokens&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-CC0200?style=for-the-badge&logo=flyway&logoColor=white)
![Swagger](https://img.shields.io/badge/Swagger-85EA2D?style=for-the-badge&logo=swagger&logoColor=black)

[Português](./README.pt.md) · **English**

[About](#about) ·
[Architecture](#architecture) ·
[Permissions](#roles-and-permissions) ·
[Getting started](#getting-started) ·
[Endpoints](#endpoints) ·
[Tests](#tests)

</div>

---

## About

The **Appointment Booking API** simulates the scheduling system of a business run by a single professional, such as a barber, a manicurist or a consultant.

Clients book, view and cancel their own appointments. The professional, acting as administrator, oversees the whole schedule, books on behalf of clients and can cancel any appointment.

### Highlights

- **Stateless security:** JWT authentication with Spring Security and passwords hashed with BCrypt.
- **No double booking:** the rule is checked in the service and enforced by a unique index in the database.
- **Reusable time slots:** once canceled, a slot becomes available again.
- **Versioned database:** Flyway creates and evolves the tables automatically.
- **Documented API:** every endpoint can be tried out in Swagger UI.

---

## Architecture

A layered application in which every request goes through security before reaching the business rules.

```mermaid
flowchart LR
    A["Client<br/>or Admin"] --> B["Security<br/>JWT and role"]
    B --> C["Controller<br/>HTTP"]
    C --> D["Service<br/>Rules"]
    D --> E["Repository<br/>Data"]
    E --> F[("PostgreSQL")]
```

### Tech stack

| Layer                  | Technology                             |
| ---------------------- | -------------------------------------- |
| Language and framework | Java 21, Spring Boot 3                 |
| Security               | Spring Security, JWT, BCrypt           |
| Persistence            | PostgreSQL, Spring Data JPA, Hibernate |
| Migrations             | Flyway                                 |
| Tests                  | JUnit 5, Mockito, MockMvc              |
| Documentation          | SpringDoc OpenAPI (Swagger UI)         |
| Build                  | Maven                                  |

---

## Roles and permissions

| Action                  | Endpoint                    |     CLIENT     |    ADMIN     |
| ----------------------- | --------------------------- | :------------: | :----------: |
| Create account          | `POST /auth/register`       |     Public     |    Public    |
| Log in                  | `POST /auth/login`          |     Public     |    Public    |
| Book                    | `POST /appointments`        | For themselves | For a client |
| View own appointments   | `GET /appointments/me`      |       ✅       |      ❌      |
| View the whole schedule | `GET /appointments`         |       ❌       |      ✅      |
| Cancel                  | `DELETE /appointments/{id}` |    Own only    |     Any      |

> [!NOTE]
> Every account registered through the API is created as CLIENT. To set up an administrator, see [Create an ADMIN](#create-an-admin).

### Business rules

1. Appointments cannot be booked in the past.
2. Each time slot holds only one active appointment.
3. A canceled time slot becomes available again.
4. A CLIENT always books in their own name and cannot send `clientId`.
5. An ADMIN must provide the `clientId` of a user with the CLIENT role.

---

## Getting started

**Prerequisites:** Java 21 and PostgreSQL. Maven comes with the project through the Maven Wrapper.

**1. Clone the repository**

```bash
git clone https://github.com/FL4V10ARC/Appointment-booking-api.git
cd Appointment-booking-api
```

**2. Create the database**

```sql
CREATE DATABASE appointment_booking;
```

**3. Configure the application**

```bash
cp src/main/resources/application.properties.example src/main/resources/application.properties
```

Edit the copied file with your own values:

| Property                     | Description                                            |
| ---------------------------- | ------------------------------------------------------ |
| `spring.datasource.url`      | Database address                                       |
| `spring.datasource.username` | PostgreSQL user                                        |
| `spring.datasource.password` | PostgreSQL password                                    |
| `jwt.secret`                 | Token signing key, with **at least 32 characters**     |
| `jwt.expiration`             | Token lifetime in milliseconds (`86400000` = 24 hours) |

> [!IMPORTANT]
> `application.properties` holds credentials and is listed in `.gitignore`. Do not commit it.

**4. Start the application**

```bash
./mvnw spring-boot:run
```

On Windows, use `.\mvnw.cmd spring-boot:run`. The API runs at `http://localhost:8080`.

### Create an ADMIN

Register a user through `POST /auth/register` and change their role in the database:

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'admin@email.com';
```

---

## Endpoints

Appointment routes require the `Authorization: Bearer <token>` header.

<details>
<summary><b>Register and log in</b></summary>

```http
POST /auth/register
Content-Type: application/json

{
  "name": "João",
  "email": "joao@email.com",
  "password": "123456"
}
```

```http
POST /auth/login
Content-Type: application/json

{
  "email": "joao@email.com",
  "password": "123456"
}
```

Login returns the JWT in the `token` field.

</details>

<details>
<summary><b>Create an appointment</b></summary>

As CLIENT:

```http
POST /appointments
Authorization: Bearer <token>
Content-Type: application/json

{
  "appointmentTime": "2030-12-01T10:00:00"
}
```

As ADMIN, on behalf of a client:

```http
POST /appointments
Authorization: Bearer <token>
Content-Type: application/json

{
  "appointmentTime": "2030-12-01T10:00:00",
  "clientId": 2
}
```

Response `201 Created`:

```json
{
  "id": 1,
  "clientEmail": "joao@email.com",
  "appointmentTime": "2030-12-01T10:00:00",
  "status": "SCHEDULED"
}
```

</details>

<details>
<summary><b>View and cancel</b></summary>

```http
GET /appointments/me
Authorization: Bearer <token>
```

```http
GET /appointments
Authorization: Bearer <token>
```

```http
DELETE /appointments/1
Authorization: Bearer <token>
```

Queries return `200 OK`, and cancellation returns `204 No Content`.

</details>

### Error responses

| Status | When it happens                      |
| :----: | ------------------------------------ |
| `400`  | Invalid data or broken business rule |
| `401`  | Missing, invalid or expired token    |
| `403`  | Role not allowed on the route        |

`400` errors share a single format:

```json
{
  "timestamp": "2030-11-20T14:30:00",
  "status": 400,
  "error": "Business Error",
  "message": "Time slot already taken",
  "path": "/appointments"
}
```

### Swagger UI

With the application running, open `http://localhost:8080/swagger-ui/index.html`. Log in, copy the token, click **Authorize** and paste only the token, without the `Bearer` prefix.

![Swagger UI](./docs/swagger-home.jpeg)

---

## Tests

```bash
./mvnw test
```

| Suite                  | What is verified                                                                                                            |
| ---------------------- | --------------------------------------------------------------------------------------------------------------------------- |
| **AppointmentService** | Creation by CLIENT and ADMIN, missing or forbidden `clientId`, past dates, time slot conflicts and cancellation permissions |
| **UserService**        | Registration, duplicate email, login, invalid password and non-existent user                                                |
| **JWT authentication** | Valid, missing, invalid, expired, wrongly signed tokens and tokens from another user                                        |

The startup test uses the PostgreSQL database configured in step 3, so it must be running.

---

<div align="center">

### Author

**Flávio Carvalho**

Software Engineering student · Java Backend Developer

[![LinkedIn](https://img.shields.io/badge/LinkedIn-0A66C2?style=for-the-badge&logo=linkedin&logoColor=white)](https://www.linkedin.com/in/flavio-h-carvalho)
[![GitHub](https://img.shields.io/badge/GitHub-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/FL4V10ARC)
[![Email](https://img.shields.io/badge/Email-D14836?style=for-the-badge&logo=gmail&logoColor=white)](mailto:flaviocarvalho9029@gmail.com)

</div>
