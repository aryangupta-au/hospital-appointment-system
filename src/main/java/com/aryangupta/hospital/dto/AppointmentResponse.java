package com.aryangupta.hospital.dto;

import com.aryangupta.hospital.model.Appointment;
import java.time.Instant;

public record AppointmentResponse(long id, long doctorId, long patientId, Instant startsAt,
                                  Instant endsAt, String status, String reason) {
    public static AppointmentResponse from(Appointment a) {
        return new AppointmentResponse(a.id(), a.doctorId(), a.patientId(),
                a.startsAt(), a.endsAt(), a.status().name(), a.reason());
    }
}
