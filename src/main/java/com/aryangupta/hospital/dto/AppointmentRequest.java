package com.aryangupta.hospital.dto;

import java.time.Instant;

public record AppointmentRequest(long doctorId, long patientId, Instant startsAt,
                                 Instant endsAt, String reason, String notes) {}
