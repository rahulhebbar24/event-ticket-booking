# EventHub – Event Ticket Booking System

An event ticket booking application developed for the Incubyte Software Craftsperson Apprenticeship Assessment.

EventHub enables users to discover events, book tickets, view booking history and cancel reservations. Administrators can create, update and delete events and manage ticket availability.

## Features

### User Features
- User registration and login
- JWT-based authentication
- Browse upcoming events
- Search by event name, venue and category
- Filter by date range and ticket price
- Book tickets with quantity validation
- View personal booking history
- Cancel eligible bookings
- Automatic seat restoration after cancellation
- Responsive user interface

### Admin Features
- Create new events
- Update existing event details
- Delete events without booking records
- Add available seats
- Role-based access control

## Technology Stack

### Backend
- Java 21
- Spring Boot
- Spring Security
- Spring Data JPA
- Hibernate
- PostgreSQL
- JWT
- Maven

### Frontend
- React.js
- JavaScript
- HTML5
- CSS3
- Tailwind CSS
- React Router
- Vite

### Testing and Development
- JUnit 5
- Mockito
- MockMvc
- JaCoCo
- Vitest
- React Testing Library
- ESLint
- Git and GitHub

## Architecture

The application follows a layered architecture with separation of responsibilities.

```text
React Frontend
      |
      | REST API / JSON / JWT
      |
Spring Boot Controllers
      |
Service Layer
      |
Repository Layer
      |
PostgreSQL Database
```

The backend uses controllers for HTTP requests, services for business logic, repositories for persistence, DTOs for data transfer and centralized exception handling.

## Project Structure

```text
event-ticket-booking/
├── backend/
│   ├── src/main/java/com/eventhub/
│   │   ├── config/
│   │   ├── controller/
│   │   ├── dto/
│   │   ├── exception/
│   │   ├── model/
│   │   ├── repository/
│   │   ├── security/
│   │   ├── service/
│   │   └── specification/
│   ├── src/test/
│   └── pom.xml
├── frontend/
│   ├── src/
│   │   ├── api/
│   │   ├── components/
│   │   ├── context/
│   │   ├── pages/
│   │   └── test/
│   └── package.json
├── screenshots/
├── prompts/
├── reports/
└── README.md
```

## Getting Started

### Prerequisites

- Java 21
- Node.js compatible with the project's Vite version
- npm
- PostgreSQL
- Git

### 1. Clone the Repository

```bash
git clone https://github.com/rahulhebbar24/event-ticket-booking.git
cd event-ticket-booking
```

### 2. Configure PostgreSQL

Create separate application and testing databases.

```sql
CREATE DATABASE eventhub;
CREATE DATABASE eventhub_test;
```

The test database is separate because the integration tests use create-drop schema generation.

### 3. Configure Backend Environment Variables

Open PowerShell in the backend directory.

```powershell
cd backend

$env:DB_USERNAME = "postgres"
$securePassword = Read-Host "Enter PostgreSQL password" -AsSecureString
$env:DB_PASSWORD = [PSCredential]::new("postgres", $securePassword).GetNetworkCredential().Password

$bytes = New-Object byte[] 64
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()
```

Database credentials and JWT secrets are supplied through environment variables rather than hardcoded into the application configuration.

Generating a new JWT secret invalidates previously issued tokens.

### 4. Start the Backend

```powershell
.\mvnw.cmd spring-boot:run
```

Backend URL:

http://localhost:8080

### 5. Start the Frontend

Open another terminal from the project root.

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

Frontend URL:

http://localhost:5173

The Vite development proxy forwards API requests to the Spring Boot backend.

## Admin Account Setup

Register an account through the application.

For local development, an authorized database administrator can assign the ADMIN role to that account.

```sql
UPDATE users
SET role = 'ADMIN'
WHERE email = 'admin@eventhub.com'
AND role = 'USER';
```

Register the account with the specified email before executing the SQL command. Log out and log in again to receive a JWT containing the updated role.

Public registration assigns the USER role by default.

## REST API Endpoints

| Method | Endpoint | Access |
|---|---|---|
| POST | /api/auth/register | Public |
| POST | /api/auth/login | Public |
| GET | /api/events | Authenticated |
| GET | /api/events/search | Authenticated |
| GET | /api/events/{id} | Authenticated |
| POST | /api/events | Admin |
| PUT | /api/events/{id} | Admin |
| DELETE | /api/events/{id} | Admin |
| POST | /api/events/{id}/add-seats | Admin |
| POST | /api/events/{id}/book | Authenticated |
| GET | /api/bookings/me | Authenticated |
| GET | /api/bookings/{id} | Booking owner |
| POST | /api/bookings/{id}/cancel | Booking owner |

Protected endpoints require the following header:

```text
Authorization: Bearer <JWT_TOKEN>
```

### Ticket Booking Request

```json
{
  "tickets": 2
}
```

### Add Seats Request

```json
{
  "seats": 50
}
```

## Business Rules

- Event codes must be unique.
- Ticket quantities must be positive whole numbers.
- Booking quantities cannot exceed available seats.
- Past events cannot be booked.
- Booking prices are calculated using the ticket price at booking time.
- Only the booking owner can access or cancel their booking.
- Bookings cannot be cancelled after the event starts.
- Cancelled bookings cannot be cancelled again.
- Cancellation restores the reserved seats.
- Concurrent inventory operations use database locking.
- Updating event details preserves current seat availability.
- Events with existing booking records cannot be deleted.

The deletion restriction preserves booking history and database integrity.

## Test-Driven Development

Development followed iterative Red-Green-Refactor cycles.

1. Red: Write tests describing the expected behavior.
2. Green: Implement the functionality required to pass the tests.
3. Refactor: Improve readability and maintainability while keeping tests passing.

Tests cover authentication, authorization, validation, event management, searching, booking ownership, cancellation, inventory consistency and concurrent operations.

Related TDD iterations were grouped into feature commits during development. Consequently, not every individual Red-Green-Refactor transition has a separate Git commit.

## Running Tests

### Backend

Configure the required environment variables in the testing terminal before running the tests.

```powershell
cd backend
.\mvnw.cmd clean test
```

Generate and open the JaCoCo report:

```powershell
Start-Process target/site/jacoco/index.html
```

### Frontend

```powershell
cd frontend
npm.cmd ci
npm.cmd test
npm.cmd run build
npm.cmd run lint
```

## Test Results

| Component | Passed | Failures |
|---|---:|---:|
| Backend | 315 | 0 |
| Frontend | 31 | 0 |
| Total | 346 | 0 |

### Backend Code Coverage

| Metric | Coverage |
|---|---:|
| Instruction coverage (JaCoCo display) | 96% |
| Branch coverage | 82% |
| Line coverage | 97.10% |
| Method coverage | 98.44% |
| Class coverage | 100% |

The frontend production build and ESLint checks also passed.

All four admin dashboard operations were manually verified.

Detailed reports:

- [Test Report](reports/test-report.md)
- [JaCoCo Coverage Report](reports/jacoco/index.html)

## Application Screenshots

Application screenshots are available in the [screenshots](screenshots/) directory.
### Login
![Login](screenshots/login.png)

### Registration
![Registration](screenshots/register.png)

### Explore Events
![Explore Events](screenshots/events.png)

### Search and Filtering
![Search](screenshots/search-filter.png)

### Ticket Booking
![Booking](screenshots/booking-success.png)

### My Bookings
![My Bookings](screenshots/my-bookings.png)

### Booking Cancellation
![Cancellation](screenshots/cancellation.png)

### Admin Dashboard
![Admin Dashboard](screenshots/admin-dashboard.png)

### Create Event
![Create Event](screenshots/admin-create-event.png)

### Update Event
![Update Event](screenshots/admin-edit-event.png)

### Add Seats
![Add Seats](screenshots/admin-add-seats.png)

### Delete Event
![Delete Event](screenshots/admin-delete-event.png)

### JaCoCo Test Coverage
![Coverage](screenshots/jacoco-coverage.png)


## Design Decisions

- BCrypt password hashing protects stored passwords.
- JWT authentication enables stateless API security.
- Role-based authorization restricts administrative operations.
- PostgreSQL provides persistent relational storage.
- Transaction management and pessimistic locking protect ticket inventory.
- Centralized exception handling provides consistent API errors.
- Separate frontend and backend modules improve maintainability.
- Reusable frontend utilities support focused unit testing.

## Known Limitations

- Admin accounts are provisioned manually for local development.
- The application is configured for local execution.
- Event deletion is restricted when booking records exist.
- Seat availability can be increased through the dedicated endpoint rather than overwritten during event editing.
- Frontend automated tests cover authentication, route protection, API behavior and utility functions. Complete dashboard workflows were additionally verified manually.
- Backend coverage is high but not complete, particularly for model and security branches.

## My AI Usage

### AI Tool Used

ChatGPT by OpenAI.

### How AI Was Used

ChatGPT assisted throughout development with:

- Project planning and architecture
- Test-Driven Development guidance
- Test case generation
- Backend and frontend implementation
- Spring Boot and PostgreSQL configuration
- JWT authentication and authorization
- Debugging compilation and runtime errors
- Concurrency and inventory consistency
- Code coverage analysis
- Git commit messages
- Documentation preparation

AI-generated suggestions were applied iteratively, with tests and application behavior checked locally.

### Reflection

AI assistance accelerated development and helped identify issues such as invalid ticket quantities, authorization gaps, concurrent inventory updates and Hibernate lazy-loading errors.

The development process reinforced the importance of validating AI-generated code rather than assuming it is correct. Automated tests, database behavior and manual application verification were used to evaluate the implementation.

An important learning was that passing unit tests alone does not guarantee correct integration behavior. The booking history lazy-loading issue demonstrated the importance of testing actual application workflows.

### AI Collaboration Records

AI conversation records are included in the [prompts](prompts/) directory.

AI-assisted commits include a ChatGPT co-author trailer.

## Author

Rahul R Hebbar

GitHub: https://github.com/rahulhebbar24

Developed for the Incubyte Software Craftsperson Apprenticeship Assessment.