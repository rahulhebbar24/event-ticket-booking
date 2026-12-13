# EventHub – Test Execution Report

## Project Information

- Project: EventHub – Event Ticket Booking System
- Developer: Rahul R Hebbar
- Assessment: Incubyte Software Craftsperson Apprenticeship
- Test execution date: 13 December 2026
- Development methodology: Test-Driven Development

## Executive Summary

The backend and frontend automated test suites completed successfully with 346 passing tests and no reported failures.

The frontend production build and ESLint checks completed successfully. Administrative event management operations were also manually verified.

## Automated Test Results

| Component | Tests | Passed | Failures | Errors |
|---|---:|---:|---:|---:|
| Backend | 315 | 315 | 0 | 0 |
| Frontend | 31 | 31 | 0 | 0 |
| Total | 346 | 346 | 0 | 0 |

## Backend Test Execution

Command:

```powershell
.\mvnw.cmd test
```

Actual result:

```text
Tests run: 315, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Execution time: 1 minute 46 seconds.

### Backend Testing Scope

- User registration
- Duplicate email validation
- Password hashing
- User login
- JWT generation and validation
- Role-based authorization
- Protected API endpoints
- Event creation and validation
- Duplicate event code prevention
- Event updating and deletion
- Event searching and filtering
- Upcoming event retrieval
- Ticket booking validation
- Insufficient seat handling
- Past event restrictions
- Booking ownership
- Booking history
- Booking cancellation
- Seat restoration
- Duplicate cancellation prevention
- Admin seat addition
- Concurrent inventory operations
- Event deletion safety
- API exception handling

## Frontend Test Execution

Command:

```powershell
npm.cmd test
```

Actual result:

```text
Test Files  6 passed (6)
Tests       31 passed (31)
```

| Test File | Passed |
|---|---:|
| auth.test.jsx | 4 |
| protectedRoute.test.jsx | 4 |
| api.test.js | 4 |
| events.test.js | 8 |
| bookings.test.js | 5 |
| admin.test.js | 6 |
| Total | 31 |

## Backend JaCoCo Coverage

| Metric | Covered | Total | Coverage |
|---|---:|---:|---:|
| Instructions | 1992 | 2054 | 96.98% |
| Branches | 174 | 212 | 82.08% |
| Lines | 636 | 655 | 97.10% |
| Methods | 126 | 128 | 98.44% |
| Classes | 34 | 34 | 100% |

The JaCoCo HTML report displays instruction coverage as 96% and branch coverage as 82% using whole-number percentages.

### Package-Level Coverage

| Package | Instruction Coverage | Branch Coverage |
|---|---:|---:|
| Controller | 100% | 100% |
| Service | 97% | 85% |
| Security | 97% | 71% |
| DTO | 100% | N/A |
| Configuration | 100% | N/A |
| Specification | 100% | 85% |
| Exception | 100% | 100% |
| Model | 88% | 50% |
| Main application | 37% | N/A |

[Complete JaCoCo HTML Report](jacoco/index.html)

## Manual Integration Verification

| Scenario | Observed Result | Status |
|---|---|---|
| User login | Authentication successful | PASS |
| Upcoming events | Music Festival displayed | PASS |
| Ticket booking | Booking created and inventory reduced | PASS |
| Booking history | Personal bookings displayed | PASS |
| Booking cancellation | Status changed to CANCELLED | PASS |
| Seat restoration | Availability increased from 146 to 148 | PASS |
| Admin event creation | Bengaluru Tech Summit created | PASS |
| Past event creation | Invalid event rejected | PASS |
| Admin event update | Ticket price changed from 700 to 800 | PASS |
| Admin seat addition | Availability increased from 100 to 150 | PASS |
| Admin event deletion | Tech Summit removed from event list | PASS |
| Existing event inventory | Music Festival remained at 148 seats | PASS |

## Production Build and Code Quality

### Frontend Production Build

```powershell
npm.cmd run build
```

Result: SUCCESS.

### ESLint

```powershell
npm.cmd run lint
```

Result: SUCCESS. No lint errors reported.

## TDD Evidence

Development used iterative Red-Green-Refactor cycles.

Examples include:

- Duplicate email validation
- Authentication and authorization
- Ticket quantity validation
- Booking cancellation rules
- Concurrent inventory consistency
- Event deletion restrictions
- Frontend authentication and utility functions

Related changes were grouped into descriptive feature commits.

## Defects Identified and Resolved

### Invalid Ticket Quantities

Fractional ticket quantities could be incorrectly accepted.

Resolution: Strict integer deserialization and quantity validation.

### Guest Access to Protected Events

Unauthenticated users could access event endpoints.

Resolution: Updated security rules to require authentication.

### Inventory Overwrite During Event Updates

Updating event details could overwrite current seat availability.

Resolution: Preserve existing inventory and use a dedicated seat addition operation with database locking.

### Event Deletion With Existing Bookings

Deleting events with booking records could compromise booking history.

Resolution: Reject deletion when associated booking records exist.

### Booking History Lazy Loading

Accessing event details while constructing booking responses caused a Hibernate LazyInitializationException.

Resolution: Use repository entity graphs to load the required associations.

The booking history and cancellation workflows were manually reverified, and all 315 existing backend tests passed afterward.

## Testing Limitations

- JaCoCo coverage applies to the backend only.
- Frontend coverage percentages were not measured.
- Complete admin dashboard workflows were manually tested rather than covered by dedicated end-to-end automated tests.
- A dedicated regression test for the observed lazy-loading defect was not added.
- Full cross-browser and mobile-device testing was not performed.
- Coverage does not establish the absence of all possible defects.

## Conclusion

The recorded automated test executions passed with 346 successful tests and no reported failures.

Backend coverage demonstrates substantial exercise of the implemented application logic, while manual integration verification confirms the observed booking and administrative workflows.

The application is ready for final submission checks.