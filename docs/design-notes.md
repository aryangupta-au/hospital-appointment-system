# Design notes

## Overlap semantics

Appointments are half-open intervals `[startsAt, endsAt)`. Two appointments
overlap when `a.startsAt < b.endsAt && b.startsAt < a.endsAt`. This single
definition is used in three places, which must stay consistent:

1. `Appointment.overlaps(...)` in the model;
2. `AppointmentService.assertNoConflict(...)` for doctor and patient checks;
3. the PostgreSQL exclusion constraints using `tstzrange(starts_at, ends_at, '[)')`.

Only `SCHEDULED` appointments block a slot. Cancelled, completed and no-show
appointments remain for history but never cause a conflict, which is also why
the SQL constraints carry `WHERE (status = 'SCHEDULED')`.

## Why synchronised service methods?

`book`, `cancel` and `reschedule` are `synchronized` so the in-memory
check-then-insert sequence is atomic within one JVM. That is a local safety
net, not the real guarantee: with multiple app instances only the database
exclusion constraint can prevent a double-booking, and a JDBC implementation
should translate its violation into the same `409 Conflict` response.

## Waiting-list promotion

When an appointment is cancelled, the service looks for the first waiting
entry (priority descending, then earliest joined) that:

- is still `WAITING`;
- targets the freed doctor, or any doctor in the freed doctor's department;
- has a preferred window covering the freed appointment.

That entry becomes `OFFERED`. Accepting an offer (turning it into a booking)
and expiring stale offers are deliberately left as follow-up work; the status
values already exist in both the Java enum and the SQL check constraint.

## Time handling

- All stored and compared times are `Instant`s (UTC).
- The `Clock` is injected, so "cannot book in the past" is deterministic in
  tests and uses the system clock in production wiring.
- Slot generation is the one place local time matters: clinic opening hours
  plus a `ZoneId` (for example `Australia/Melbourne`) are converted to
  instants, so daylight-saving transitions are handled by `java.time`.

## Validation boundaries

Controllers accept DTOs and delegate immediately. All rules — required text,
email and phone shape, duplicate emails, date-of-birth checks, duration and
past-booking rules — live in the service/util layer, so the REST API, the
plain-Java tests and any future interface all enforce exactly the same rules.
Errors map to HTTP as: `IllegalArgumentException` → 400,
`NotFoundException` → 404, `ConflictException` → 409.
