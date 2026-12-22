package com.aryangupta.hospital.model;

import java.time.Instant;

/** A candidate time slot for a doctor, marked available or booked. */
public record AppointmentSlot(long doctorId, Instant startsAt, Instant endsAt, boolean available) {
}
