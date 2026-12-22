package com.aryangupta.hospital.model;

import java.time.Instant;
import java.util.Objects;

/** doctorId / departmentId are nullable: a patient may wait for a specific doctor or any doctor in a department. */
public record WaitingListEntry(long id, long patientId, Long doctorId, Long departmentId,
                               Instant preferredStart, Instant preferredEnd, int priority,
                               WaitingListStatus status, Instant createdAt) {
    public WaitingListEntry {
        Objects.requireNonNull(preferredStart, "preferredStart");
        Objects.requireNonNull(preferredEnd, "preferredEnd");
        Objects.requireNonNull(status, "status");
        if (!preferredEnd.isAfter(preferredStart))
            throw new IllegalArgumentException("preferredEnd must be after preferredStart");
        if (doctorId == null && departmentId == null)
            throw new IllegalArgumentException("Waiting list entry needs a doctor or a department");
        if (priority < 0 || priority > 10)
            throw new IllegalArgumentException("priority must be between 0 and 10");
    }
    public WaitingListEntry withId(long newId) {
        return new WaitingListEntry(newId, patientId, doctorId, departmentId, preferredStart, preferredEnd, priority, status, createdAt);
    }
    public WaitingListEntry withStatus(WaitingListStatus newStatus) {
        return new WaitingListEntry(id, patientId, doctorId, departmentId, preferredStart, preferredEnd, priority, newStatus, createdAt);
    }
}
