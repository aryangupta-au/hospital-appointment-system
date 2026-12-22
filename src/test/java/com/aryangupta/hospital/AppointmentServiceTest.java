package com.aryangupta.hospital;

import static org.junit.jupiter.api.Assertions.*;
import com.aryangupta.hospital.config.SeedData;
import com.aryangupta.hospital.dto.AppointmentRequest;
import com.aryangupta.hospital.repository.*;
import com.aryangupta.hospital.service.*;
import java.time.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * JUnit 5 version of the core booking checks, run with `mvn test`.
 * The same scenarios are covered without any dependency by TestRunner.
 */
class AppointmentServiceTest {
    private AppointmentService service;
    private long doctorId;
    private long patientId;
    private long patient2Id;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2027-01-01T00:00:00Z"), ZoneOffset.UTC);
        var departments = new InMemoryRepositories.Departments();
        var doctors = new InMemoryRepositories.Doctors();
        var patients = new InMemoryRepositories.Patients();
        SeedData.load(departments, doctors, patients);
        service = new AppointmentService(new InMemoryRepositories.Appointments(), doctors, patients,
                new InMemoryRepositories.WaitingList(), clock);
        doctorId = doctors.findAll().get(0).id();
        patientId = patients.findAll().get(0).id();
        patient2Id = patients.findAll().get(1).id();
    }

    @Test
    void overlappingBookingForSameDoctorIsRejected() {
        Instant start = Instant.parse("2027-01-15T09:00:00Z");
        service.book(new AppointmentRequest(doctorId, patientId, start, start.plusSeconds(1800), "Check-up", ""));
        assertThrows(ConflictException.class, () -> service.book(new AppointmentRequest(
                doctorId, patient2Id, start.plusSeconds(600), start.plusSeconds(2400), "Clash", "")));
    }

    @Test
    void backToBackBookingIsAllowed() {
        Instant start = Instant.parse("2027-01-15T09:00:00Z");
        service.book(new AppointmentRequest(doctorId, patientId, start, start.plusSeconds(1800), "Check-up", ""));
        assertDoesNotThrow(() -> service.book(new AppointmentRequest(
                doctorId, patient2Id, start.plusSeconds(1800), start.plusSeconds(3600), "Next", "")));
    }
}
