package com.aryangupta.hospital.model;

import java.time.Instant;
import java.util.Objects;

public record Appointment(long id, long doctorId, long patientId, Instant startsAt, Instant endsAt,
                          AppointmentStatus status, String reason, String notes,
                          Instant createdAt, Instant updatedAt) {
    public Appointment {
        Objects.requireNonNull(startsAt, "startsAt");
        Objects.requireNonNull(endsAt, "endsAt");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(reason, "reason");
        if (!endsAt.isAfter(startsAt)) throw new IllegalArgumentException("endsAt must be after startsAt");
        notes = notes == null ? "" : notes;
    }
    /** Half-open overlap: an appointment ending at 10:00 does not clash with one starting at 10:00. */
    public boolean overlaps(Instant otherStart, Instant otherEnd) {
        return startsAt.isBefore(otherEnd) && otherStart.isBefore(endsAt);
    }
    public Appointment withId(long newId) {
        return new Appointment(newId, doctorId, patientId, startsAt, endsAt, status, reason, notes, createdAt, updatedAt);
    }
    public Appointment withStatus(AppointmentStatus newStatus, Instant now) {
        return new Appointment(id, doctorId, patientId, startsAt, endsAt, newStatus, reason, notes, createdAt, now);
    }
    public Appointment rescheduledTo(Instant newStart, Instant newEnd, Instant now) {
        return new Appointment(id, doctorId, patientId, newStart, newEnd, status, reason, notes, createdAt, now);
    }
}
