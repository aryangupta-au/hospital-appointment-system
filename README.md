# Hospital Appointment System

![Hospital Appointment System banner](assets/banner.svg)

A Java 17 hospital appointment booking system built with a Spring Boot-style
layered architecture, a PostgreSQL schema, and Docker. The core booking rules
are deliberately framework-free plain Java, so they can be read, tested and
reused without Spring — Spring sits at the edges (REST controllers and wiring).

> **Sample data:** every doctor, patient and appointment in the seed data,
> tests and images is fictional. No real people, no real medical data, and no
> secrets are included in this repository.

## Why I built this

Double-booking is the classic failure of appointment systems: two receptionists
book the same doctor at the same time, and the clash is only discovered when
both patients arrive. I wanted to build a small system that treats that problem
seriously at **two** levels:

1. **Service layer** — `AppointmentService` checks for overlapping scheduled
   appointments for both the doctor *and* the patient before booking or
   rescheduling, and rejects clashes with a clear conflict error (HTTP 409).
2. **Database layer** — the PostgreSQL schema uses an
   [exclusion constraint](https://www.postgresql.org/docs/current/ddl-constraints.html#DDL-CONSTRAINTS-EXCLUSION)
   (`EXCLUDE USING gist ... tstzrange(starts_at, ends_at, '[)') WITH &&`), so
   even two concurrent requests that race past the service check cannot both
   insert overlapping appointments for the same doctor or patient.

Back-to-back appointments are allowed: the half-open range `'[)'` means an
appointment ending at 09:30 does not clash with one starting at 09:30.

## Features

- **Departments, doctors and patients** — create and search records, with
  validation for email format, phone format, duplicate emails and dates of
  birth in the past.
- **Appointment booking with conflict checks** — doctor overlap, patient
  overlap, inactive doctors, bookings in the past, and duration limits
  (5 minutes to 4 hours) are all rejected with specific errors.
- **Cancellation** — cancelling frees the slot and automatically offers it to
  the best matching waiting-list entry (highest priority, then longest
  waiting) whose preferred window covers the freed time.
- **Rescheduling** — moves a scheduled appointment after re-running the full
  conflict check, ignoring the appointment itself.
- **Waiting list** — patients can wait for a specific doctor or for any doctor
  in a department, with a priority from 0 to 10.
- **Appointment slots** — generate fixed-length slots for a doctor's day in a
  given time zone (for example `Australia/Melbourne`) and see which are
  available or already booked.
- **Search and filtering** — doctors by name/specialisation/department,
  patients by name/email, appointments by doctor/patient/status/time range.
- **REST API** — Spring controllers with DTOs and consistent error responses:
  `400` for invalid input, `404` for unknown records, `409` for conflicts.
- **PostgreSQL schema** — tables, foreign keys, check constraints, indexes and
  the overlap exclusion constraints described above.
- **Docker** — multi-stage `Dockerfile` (Maven build, slim JRE runtime,
  non-root user) and a `docker-compose.yml` with PostgreSQL 16, a healthcheck
  and schema/seed initialisation.

## Architecture

![Architecture diagram](assets/architecture.svg)

```text
src/main/java/com/aryangupta/hospital/
├── HospitalApplication.java      Spring Boot entry point + fictional seed loader
├── controller/                   REST controllers + error mapping (Spring)
├── service/                      Booking rules and validation (framework-free)
├── repository/                   Repository interfaces + in-memory implementations
├── model/                        Records: Department, Doctor, Patient,
│                                 Appointment, AppointmentSlot, WaitingListEntry
├── dto/                          Request/response objects for the API
├── config/                       Spring wiring (AppConfig) and fictional SeedData
└── util/                         Shared input validation
src/main/resources/
├── application.properties
└── db/schema.sql, db/seed.sql    PostgreSQL schema and fictional seed data
src/test/java/com/aryangupta/hospital/
├── TestRunner.java               Plain-Java test harness (no dependencies)
└── AppointmentServiceTest.java   JUnit 5 tests for `mvn test`
```

The dependency direction is one-way: controllers depend on services, services
depend on repository *interfaces*, and the model depends on nothing. That is
what lets the core compile and test with only a JDK, and what would let the
in-memory repositories be swapped for JDBC/JPA implementations without
touching the booking rules.

### Reception dashboard mockup

![Dashboard mockup](assets/dashboard.svg)

An original mockup of how a reception dashboard could present this API —
today's appointments, open slots, the waiting list and cancellations. It is a
design illustration with fictional data, not a screenshot of a running product.

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Java 17 (records, `java.time`, streams) |
| Framework | Spring Boot 3.3 (Web, Validation, JDBC) via `pom.xml` |
| Database | PostgreSQL 16 (`btree_gist` exclusion constraints) |
| Build | Maven (JDK 17 required) |
| Containers | Docker + Docker Compose |
| Tests | Plain-Java `TestRunner` harness + JUnit 5 |

## Getting started

### Option A — Docker Compose (app + PostgreSQL)

```bash
cp .env.example .env        # local development values; change the password
docker compose up --build
```

The API is then available at `http://localhost:8080`, for example
`GET http://localhost:8080/api/health`. PostgreSQL initialises itself from
`src/main/resources/db/schema.sql` and `seed.sql` on first start.

### Option B — Maven with a local JDK 17

```bash
mvn spring-boot:run
```

By default the app wires the in-memory repositories and loads the fictional
seed data, so it runs with no database at all. Set
`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and
`SPRING_DATASOURCE_PASSWORD` to point at PostgreSQL when you add JDBC
repository implementations.

### Option C — Compile and test the core with only a JDK 17

The model, service, repository, DTO and config seed classes have no Spring
dependency, so the booking rules can be verified without Maven:

```bash
mkdir -p out
javac -d out $(find src/main/java -name '*.java' \
  | grep -v controller | grep -v HospitalApplication | grep -v AppConfig)
javac -cp out -d out src/test/java/com/aryangupta/hospital/TestRunner.java
java -cp out com.aryangupta.hospital.TestRunner
```

> **Honest build note:** this project was authored in an environment without a
> JDK, so the code was written and reviewed carefully but not compiled there.
> The commands above (or `mvn test`) are the first compile check to run on a
> machine with JDK 17 — if anything does not compile, that is a bug to fix,
> not expected behaviour.

## API endpoints

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/api/health` | Service health check |
| `GET` | `/api/doctors?q=&departmentId=&activeOnly=` | Search/filter doctors |
| `GET` | `/api/doctors/{id}` | Get one doctor |
| `POST` | `/api/doctors` | Create a doctor |
| `GET` | `/api/patients?q=` | Search patients |
| `GET` | `/api/patients/{id}` | Get one patient |
| `POST` | `/api/patients` | Create a patient |
| `GET` | `/api/appointments?doctorId=&patientId=&status=` | Search/filter appointments |
| `GET` | `/api/appointments/{id}` | Get one appointment |
| `POST` | `/api/appointments` | Book an appointment (409 on overlap) |
| `POST` | `/api/appointments/{id}/cancel` | Cancel; offers slot to waiting list |
| `POST` | `/api/appointments/{id}/reschedule` | Reschedule with conflict check |
| `GET` | `/api/appointments/slots?doctorId=&day=&zone=&slotMinutes=` | Slots for a day |
| `GET` | `/api/waiting-list` | Waiting-list queue (priority order) |
| `POST` | `/api/waiting-list` | Join the waiting list |
| `POST` | `/api/waiting-list/{id}/cancel` | Leave the waiting list |

Example booking request (fictional IDs and times):

```bash
curl -X POST http://localhost:8080/api/appointments \
  -H 'Content-Type: application/json' \
  -d '{
        "doctorId": 1,
        "patientId": 1,
        "startsAt": "2027-01-15T09:00:00Z",
        "endsAt": "2027-01-15T09:30:00Z",
        "reason": "General check-up",
        "notes": ""
      }'
```

Times are ISO-8601 instants in UTC at the API boundary; the slots endpoint
accepts a `zone` such as `Australia/Melbourne` so clinic hours are expressed
in local time and converted correctly.

## Database design

`src/main/resources/db/schema.sql` creates `departments`, `doctors`,
`patients`, `appointments` and `waiting_list` with:

- foreign keys with deliberate `ON DELETE` behaviour (`RESTRICT` for
  appointments so clinical history cannot vanish, `CASCADE` for waiting-list
  entries);
- check constraints for status values, time ordering, maximum duration,
  priority range and dates of birth;
- unique constraints on department names and email addresses;
- indexes for the common lookups (doctor + time, patient + time, queue order);
- the two exclusion constraints that make overlapping scheduled appointments
  impossible per doctor and per patient.

## Testing

- `TestRunner` runs 20+ assertions with a fixed clock, covering booking,
  doctor/patient overlaps, back-to-back appointments, past bookings, duration
  limits, unknown records, rescheduling, cancellation, waiting-list promotion,
  rebooking a freed slot, search/filtering, validation failures and slot
  availability. It needs only a JDK (see Option C).
- `AppointmentServiceTest` expresses the core overlap scenarios as JUnit 5
  tests for `mvn test`.

## What I learned

- **Enforce invariants at the lowest layer that can.** A service-level check
  gives friendly errors; a database exclusion constraint gives a guarantee.
  Concurrency bugs live in the gap between "check" and "insert".
- **Half-open intervals prevent off-by-one clashes.** Modelling appointments
  as `[start, end)` makes back-to-back bookings naturally legal in both the
  Java overlap test and the SQL `tstzrange`.
- **A framework-free core is easier to test.** Injecting a `Clock` and
  repository interfaces meant every booking rule could be tested
  deterministically, with no Spring context and no database.
- **Time zones belong at the boundary.** Storing and comparing `Instant`s
  internally, and converting only when generating clinic-hour slots, avoids a
  whole class of daylight-saving mistakes.

## Limitations and next steps

- The default wiring uses in-memory repositories; JDBC implementations against
  the supplied schema are the natural next step for persistence.
- No authentication or authorisation yet — a real deployment would need staff
  login, role-based access and audit logging before handling any real data.
- No notifications (SMS/email reminders), recurring appointments or
  multi-location support.
- This is a portfolio/learning project, not a certified medical system, and it
  must not be used with real patient data as-is.

## Licence

MIT — see [LICENSE](LICENSE).

## Author

Aryan Gupta — [github.com/aryangupta-au](https://github.com/aryangupta-au)
