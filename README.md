<div align="center">
 
# Appointment Booking API
 
**REST API for appointment scheduling, built for freelancers and small businesses**
 
JWT authentication · Role-based access control · Real business rules · Automated tests
 
[![CI](https://github.com/FL4V10ARC/Appointment-booking-api/actions/workflows/ci.yml/badge.svg)](https://github.com/FL4V10ARC/Appointment-booking-api/actions/workflows/ci.yml)
 
![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)
![JWT](https://img.shields.io/badge/JWT-000000?style=for-the-badge&logo=jsonwebtokens&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-CC0200?style=for-the-badge&logo=flyway&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white)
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
 
| Layer | Technology |
|---|---|
| Language and framework | Java 21, Spring Boot 3 |
| Security | Spring Security, JWT, BCrypt |
| Persistence | PostgreSQL, Spring Data JPA, Hibernate |
| Migrations | Flyway |
| Tests | JUnit 5, Mockito, MockMvc |
| Documentation | SpringDoc OpenAPI (Swagger UI) |
| Infrastructure | Docker Compose |
| Build and CI | Maven, GitHub Actions |
 
---
 
## Roles and permissions
 
| Action | Endpoint | CLIENT | ADMIN |
|---|---|:---:|:---:|
| Create account | `POST /auth/register` | Public | Public |
| Log in | `POST /auth/login` | Public | Public |
| Book | `POST /appointments` | For themselves | For a client |
| View own appointments | `GET /appointments/me` | ✅ | ❌ |
| View the whole schedule | `GET /appointments` | ❌ | ✅ |
| List clients | `GET /users` | ❌ | ✅ |
| Cancel | `DELETE /appointments/{id}` | Own only | Any |
 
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
 
**Prerequisites:** Java 21, Git and Docker with Docker Compose. Maven comes with the project through the Maven Wrapper.
 
**1. Clone the repository**
 
```bash
git clone https://github.com/FL4V10ARC/Appointment-booking-api.git
cd Appointment-booking-api
```
 
**2. Create the configuration files**
 
```bash
cp .env.example .env
cp src/main/resources/application.properties.example src/main/resources/application.properties
```
 
These commands work on Linux, macOS and PowerShell. Then edit only `.env`, which is read by both Docker Compose and the application:
 
| Variable | Description |
|---|---|
| `DB_NAME` | Database name |
| `DB_USERNAME` | PostgreSQL user |
| `DB_PASSWORD` | PostgreSQL password, without quotes |
| `DB_URL` | Database connection URL |
| `JWT_SECRET` | Token signing key, with **at least 32 characters** |
| `JWT_EXPIRATION` | Token lifetime in milliseconds (`86400000` = 24 hours) |
 
> [!IMPORTANT]
> `.env` holds credentials and is listed in `.gitignore`. Do not commit it.
 
**3. Start the database**
 
```bash
docker compose up -d
docker compose ps
```
 
Move on once the container shows as `healthy`.
 
**4. Start the application**
 
```bash
./mvnw spring-boot:run
```
 
On Windows, use `.\mvnw.cmd spring-boot:run`. Flyway creates the tables and the API runs at `http://localhost:8080`.
 
To stop the database, use `docker compose down`. The data is kept in the `postgres_data` volume.
 
<details>
<summary><b>Password error when connecting to the database?</b></summary>
 
- **Another PostgreSQL on port 5432:** change the port to `"5433:5432"` in `docker-compose.yml` and use `localhost:5433` in `DB_URL`.
- **Password changed after the first run:** PostgreSQL keeps the old password in the volume. Use it again or change it through `psql`.
 
</details>
 
### Create an ADMIN
 
Register a user through `POST /auth/register` and open the database through the container:
 
```bash
docker exec -it appointment-booking-db psql -U postgres -d appointment_booking
```
 
Change the role, using the registered email:
 
```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'admin@email.com';
```
 
The response `UPDATE 1` confirms the change. Type `\q` to exit and log in to use the new role.
 
---
 
## Endpoints
 
Except for registration and login, every route requires the `Authorization: Bearer <token>` header.
 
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
<summary><b>List clients</b></summary>
 
ADMIN uses this route to find the `clientId` when booking on behalf of a client:
 
```http
GET /users
Authorization: Bearer <token>
```
 
Response `200 OK`:
 
```json
[
  {
    "id": 2,
    "name": "João",
    "email": "joao@email.com"
  }
]
```
 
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
 
| Status | When it happens |
|:---:|---|
| `400` | Invalid data, past date or missing `clientId` |
| `401` | Missing, invalid or expired token, or incorrect login |
| `403` | Role not allowed to perform the action |
| `404` | Appointment or client not found |
| `409` | Time slot already taken or email already registered |
 
Validation and business rule errors share a single format:
 
```json
{
  "timestamp": "2030-11-20T14:30:00",
  "status": 409,
  "error": "Conflict",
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
 
| Suite | What is verified |
|---|---|
| **AppointmentService** | Creation by CLIENT and ADMIN, missing, non-existent or forbidden `clientId`, past dates, time slot conflicts and cancellation permissions |
| **UserService** | Registration, duplicate email, login, invalid password and non-existent user |
| **JWT authentication** | Valid, missing, invalid, expired, wrongly signed tokens and tokens from another user |
| **Permissions** | Routes allowed and blocked for CLIENT and ADMIN |
 
The startup test uses the Docker Compose PostgreSQL database, so it must be running. GitHub Actions runs every test on each push and pull request to `main`.
 
---
 
<div align="center">
 
### Author
 
**Flávio Carvalho**
 
Software Engineering student · Java Backend Developer
 
[![LinkedIn](https://img.shields.io/badge/LinkedIn-0A66C2?style=for-the-badge&logo=linkedin&logoColor=white)](https://www.linkedin.com/in/flavio-h-carvalho)
[![GitHub](https://img.shields.io/badge/GitHub-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/FL4V10ARC)
[![Email](https://img.shields.io/badge/Email-D14836?style=for-the-badge&logo=gmail&logoColor=white)](mailto:flaviocarvalho9029@gmail.com)
 
</div>
