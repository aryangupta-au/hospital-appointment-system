package com.aryangupta.hospital;

import com.aryangupta.hospital.config.SeedData;
import com.aryangupta.hospital.dto.*;
import com.aryangupta.hospital.model.*;
import com.aryangupta.hospital.repository.*;
import com.aryangupta.hospital.service.*;
import java.time.*;

/**
 * Plain-Java test harness: no JUnit or Spring needed, so the framework-free
 * core can be verified with only a JDK 17:
 *
 *   javac -d out $(find src/main/java -name '*.java' | grep -v controller | grep -v HospitalApplication | grep -v AppConfig)
 *   javac -cp out -d out src/test/java/com/aryangupta/hospital/TestRunner.java
 *   java -cp out com.aryangupta.hospital.TestRunner
 *
 * Each check mirrors a JUnit test case (see AppointmentServiceTest) so the
 * same behaviour can be run under Maven with `mvn test` once JUnit is present.
 */
public class TestRunner {
    private static int passed = 0;

    public static void main(String[] args) {
        // Fixed clock so "cannot book in the past" is deterministic.
        Clock clock = Clock.fixed(Instant.parse("2027-01-01T00:00:00Z"), ZoneOffset.UTC);
        var departments = new InMemoryRepositories.Departments();
        var doctors = new InMemoryRepositories.Doctors();
        var patients = new InMemoryRepositories.Patients();
        var appointments = new InMemoryRepositories.Appointments();
        var waiting = new InMemoryRepositories.WaitingList();
        SeedData.load(departments, doctors, patients);

        var doctorService = new DoctorService(doctors, departments);
        var patientService = new PatientService(patients, clock);
        var service = new AppointmentService(appointments, doctors, patients, waiting, clock);
        var waitingService = new WaitingListService(waiting, patients, doctors, departments, clock);

        long doctorId = doctors.findAll().get(0).id();
        long patientId = patients.findAll().get(0).id();
        long patient2Id = patients.findAll().get(1).id();
        Instant t9 = Instant.parse("2027-01-15T09:00:00Z");
        Instant t930 = Instant.parse("2027-01-15T09:30:00Z");
        Instant t10 = Instant.parse("2027-01-15T10:00:00Z");
        Instant t1030 = Instant.parse("2027-01-15T10:30:00Z");

        // 1. Booking succeeds.
        Appointment first = service.book(new AppointmentRequest(doctorId, patientId, t9, t930, "Check-up", ""));
        check(first.id() > 0 && first.status() == AppointmentStatus.SCHEDULED, "book succeeds");

        // 2. Overlapping booking for same doctor is rejected.
        expect(ConflictException.class,
                () -> service.book(new AppointmentRequest(doctorId, patient2Id, t9.plusSeconds(600), t10, "Clash", "")),
                "doctor overlap rejected");

        // 3. Back-to-back booking (starts exactly when previous ends) is allowed.
        Appointment second = service.book(new AppointmentRequest(doctorId, patient2Id, t930, t10, "Follow-up", ""));
        check(second.id() != first.id(), "back-to-back allowed");

        // 4. Same patient overlapping with a different doctor is rejected.
        long otherDoctor = doctors.findAll().get(1).id();
        expect(ConflictException.class,
                () -> service.book(new AppointmentRequest(otherDoctor, patientId, t9.plusSeconds(300), t930, "Clash", "")),
                "patient overlap rejected");

        // 5. Booking in the past is rejected.
        expect(IllegalArgumentException.class,
                () -> service.book(new AppointmentRequest(doctorId, patientId,
                        Instant.parse("2026-12-01T09:00:00Z"), Instant.parse("2026-12-01T09:30:00Z"), "Past", "")),
                "past booking rejected");

        // 6. Too-short and too-long appointments are rejected.
        expect(IllegalArgumentException.class,
                () -> service.book(new AppointmentRequest(doctorId, patientId, t10, t10.plusSeconds(60), "Tiny", "")),
                "too-short rejected");
        expect(IllegalArgumentException.class,
                () -> service.book(new AppointmentRequest(doctorId, patientId, t10, t10.plusSeconds(5 * 3600), "Long", "")),
                "too-long rejected");

        // 7. Unknown doctor / patient are reported as not found.
        expect(NotFoundException.class,
                () -> service.book(new AppointmentRequest(9999, patientId, t10, t1030, "X", "")), "unknown doctor");
        expect(NotFoundException.class,
                () -> service.book(new AppointmentRequest(doctorId, 9999, t10, t1030, "X", "")), "unknown patient");

        // 8. Reschedule to a free time works; reschedule into a clash fails.
        Appointment moved = service.reschedule(second.id(), t10, t1030);
        check(moved.startsAt().equals(t10), "reschedule succeeds");
        expect(ConflictException.class, () -> service.reschedule(second.id(), t9, t930), "reschedule clash rejected");

        // 9. Waiting list: join, then cancellation offers the freed slot.
        var entry = waitingService.join(new WaitingListRequest(patient2Id, doctorId, null, t9, t930, 5));
        check(entry.status() == WaitingListStatus.WAITING, "waiting list join");
        Appointment cancelled = service.cancel(first.id());
        check(cancelled.status() == AppointmentStatus.CANCELLED, "cancel succeeds");
        check(waiting.findById(entry.id()).orElseThrow().status() == WaitingListStatus.OFFERED,
                "waiting list offered freed slot");
        expect(ConflictException.class, () -> service.cancel(first.id()), "double cancel rejected");

        // 10. Cancelled slot can be rebooked.
        Appointment rebooked = service.book(new AppointmentRequest(doctorId, patientId, t9, t930, "Rebooked", ""));
        check(rebooked.status() == AppointmentStatus.SCHEDULED, "rebook after cancel");

        // 11. Search / filter.
        check(service.search(doctorId, null, AppointmentStatus.SCHEDULED, null, null).size() == 2,
                "search by doctor + status");
        check(doctorService.search("cardio", null, true).size() == 1, "doctor search by specialisation");
        check(patientService.search("ava").size() == 1, "patient search by name");

        // 12. Validation: bad email, duplicate email, future date of birth.
        expect(IllegalArgumentException.class,
                () -> patientService.create(new PatientRequest("Test", "User", "not-an-email",
                        "+61 400 000 999", LocalDate.of(1990, 1, 1))), "bad email rejected");
        expect(ConflictException.class,
                () -> patientService.create(new PatientRequest("Ava", "Clone", "ava.example@example.invalid",
                        "+61 400 000 998", LocalDate.of(1990, 1, 1))), "duplicate patient email rejected");
        expect(IllegalArgumentException.class,
                () -> patientService.create(new PatientRequest("Future", "Baby", "future@example.invalid",
                        "+61 400 000 997", LocalDate.of(2028, 1, 1))), "future DOB rejected");

        // 13. Slot generation marks booked slots unavailable.
        var slots = service.slotsForDay(doctorId, LocalDate.of(2027, 1, 15), ZoneOffset.UTC,
                LocalTime.of(9, 0), LocalTime.of(11, 0), Duration.ofMinutes(30));
        check(slots.size() == 4, "four half-hour slots 9-11");
        check(!slots.get(0).available() && !slots.get(2).available() && slots.get(3).available(),
                "slot availability reflects bookings");

        System.out.println("All " + passed + " checks passed.");
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError("FAILED: " + label);
        passed++;
        System.out.println("ok - " + label);
    }

    private static void expect(Class<? extends RuntimeException> type, Runnable action, String label) {
        try {
            action.run();
        } catch (RuntimeException ex) {
            if (type.isInstance(ex)) { check(true, label); return; }
            throw new AssertionError("FAILED: " + label + " (wrong exception: " + ex + ")");
        }
        throw new AssertionError("FAILED: " + label + " (no exception thrown)");
    }
}
