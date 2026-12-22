package com.aryangupta.hospital.service;

import com.aryangupta.hospital.dto.AppointmentRequest;
import com.aryangupta.hospital.model.*;
import com.aryangupta.hospital.repository.*;
import com.aryangupta.hospital.util.Validation;
import java.time.*;
import java.util.List;
import java.util.Optional;

/**
 * Core booking rules, deliberately framework-free so they can be unit-tested
 * with plain Java. The same no-overlap rule is enforced in PostgreSQL by an
 * exclusion constraint (see db/schema.sql), so concurrent requests cannot
 * double-book even if they race past the check here.
 */
public class AppointmentService {
    static final Duration MAX_DURATION = Duration.ofHours(4);
    static final Duration MIN_DURATION = Duration.ofMinutes(5);

    private final AppointmentRepository appointments;
    private final DoctorRepository doctors;
    private final PatientRepository patients;
    private final WaitingListRepository waitingList;
    private final Clock clock;

    public AppointmentService(AppointmentRepository appointments, DoctorRepository doctors,
                              PatientRepository patients, WaitingListRepository waitingList, Clock clock) {
        this.appointments = appointments; this.doctors = doctors; this.patients = patients;
        this.waitingList = waitingList; this.clock = clock;
    }

    public synchronized Appointment book(AppointmentRequest req) {
        Doctor doctor = doctors.findById(req.doctorId())
                .orElseThrow(() -> new NotFoundException("Doctor " + req.doctorId() + " not found"));
        if (!doctor.active()) throw new ConflictException("Doctor " + req.doctorId() + " is not accepting bookings");
        patients.findById(req.patientId())
                .orElseThrow(() -> new NotFoundException("Patient " + req.patientId() + " not found"));
        validateWindow(req.startsAt(), req.endsAt());
        assertNoConflict(req.doctorId(), req.patientId(), req.startsAt(), req.endsAt(), null);
        Instant now = clock.instant();
        return appointments.save(new Appointment(0, req.doctorId(), req.patientId(),
                req.startsAt(), req.endsAt(), AppointmentStatus.SCHEDULED,
                Validation.requireText(req.reason(), "reason"), req.notes(), now, now));
    }

    /** Cancels an appointment and offers the freed slot to the best matching waiting-list entry. */
    public synchronized Appointment cancel(long appointmentId) {
        Appointment existing = get(appointmentId);
        if (existing.status() == AppointmentStatus.CANCELLED)
            throw new ConflictException("Appointment " + appointmentId + " is already cancelled");
        Appointment cancelled = appointments.save(existing.withStatus(AppointmentStatus.CANCELLED, clock.instant()));
        promoteFromWaitingList(cancelled);
        return cancelled;
    }

    public synchronized Appointment reschedule(long appointmentId, Instant newStart, Instant newEnd) {
        Appointment existing = get(appointmentId);
        if (existing.status() != AppointmentStatus.SCHEDULED)
            throw new ConflictException("Only a scheduled appointment can be rescheduled");
        validateWindow(newStart, newEnd);
        assertNoConflict(existing.doctorId(), existing.patientId(), newStart, newEnd, appointmentId);
        return appointments.save(existing.rescheduledTo(newStart, newEnd, clock.instant()));
    }

    public Appointment get(long id) {
        return appointments.findById(id)
                .orElseThrow(() -> new NotFoundException("Appointment " + id + " not found"));
    }

    /** Filter by doctor, patient and/or status; null means no filter. Results are chronological. */
    public List<Appointment> search(Long doctorId, Long patientId, AppointmentStatus status,
                                    Instant from, Instant to) {
        return appointments.findAll().stream()
                .filter(a -> doctorId == null || a.doctorId() == doctorId)
                .filter(a -> patientId == null || a.patientId() == patientId)
                .filter(a -> status == null || a.status() == status)
                .filter(a -> from == null || !a.startsAt().isBefore(from))
                .filter(a -> to == null || a.startsAt().isBefore(to))
                .toList();
    }

    /**
     * Generates fixed-length slots for a doctor on a day (clinic hours in the given zone)
     * and marks each available or booked against scheduled appointments.
     */
    public List<AppointmentSlot> slotsForDay(long doctorId, LocalDate day, ZoneId zone,
                                             LocalTime opens, LocalTime closes, Duration slotLength) {
        doctors.findById(doctorId).orElseThrow(() -> new NotFoundException("Doctor " + doctorId + " not found"));
        if (!closes.isAfter(opens)) throw new IllegalArgumentException("closes must be after opens");
        if (slotLength.isZero() || slotLength.isNegative())
            throw new IllegalArgumentException("slotLength must be positive");
        List<Appointment> booked = appointments.findByDoctorId(doctorId).stream()
                .filter(a -> a.status() == AppointmentStatus.SCHEDULED).toList();
        java.util.List<AppointmentSlot> slots = new java.util.ArrayList<>();
        Instant cursor = day.atTime(opens).atZone(zone).toInstant();
        Instant end = day.atTime(closes).atZone(zone).toInstant();
        while (!cursor.plus(slotLength).isAfter(end)) {
            Instant slotEnd = cursor.plus(slotLength);
            Instant s = cursor;
            boolean free = booked.stream().noneMatch(a -> a.overlaps(s, slotEnd));
            slots.add(new AppointmentSlot(doctorId, s, slotEnd, free));
            cursor = slotEnd;
        }
        return List.copyOf(slots);
    }

    private void validateWindow(Instant start, Instant end) {
        if (start == null || end == null) throw new IllegalArgumentException("startsAt and endsAt are required");
        if (!end.isAfter(start)) throw new IllegalArgumentException("endsAt must be after startsAt");
        Duration duration = Duration.between(start, end);
        if (duration.compareTo(MIN_DURATION) < 0)
            throw new IllegalArgumentException("Appointment must be at least " + MIN_DURATION.toMinutes() + " minutes");
        if (duration.compareTo(MAX_DURATION) > 0)
            throw new IllegalArgumentException("Appointment must be at most " + MAX_DURATION.toHours() + " hours");
        if (start.isBefore(clock.instant()))
            throw new IllegalArgumentException("Appointment cannot start in the past");
    }

    private void assertNoConflict(long doctorId, long patientId, Instant start, Instant end, Long ignoreId) {
        for (Appointment a : appointments.findAll()) {
            if (a.status() != AppointmentStatus.SCHEDULED) continue;
            if (ignoreId != null && a.id() == ignoreId) continue;
            if (!a.overlaps(start, end)) continue;
            if (a.doctorId() == doctorId)
                throw new ConflictException("Doctor " + doctorId + " already has an appointment overlapping this time");
            if (a.patientId() == patientId)
                throw new ConflictException("Patient " + patientId + " already has an appointment overlapping this time");
        }
    }

    /** Highest priority, then longest-waiting, entry that wants this doctor and window gets an offer. */
    private void promoteFromWaitingList(Appointment freed) {
        Optional<Doctor> doctor = doctors.findById(freed.doctorId());
        waitingList.findAll().stream()
                .filter(e -> e.status() == WaitingListStatus.WAITING)
                .filter(e -> e.doctorId() != null
                        ? e.doctorId() == freed.doctorId()
                        : doctor.isPresent() && e.departmentId() != null
                          && e.departmentId() == doctor.get().departmentId())
                .filter(e -> !e.preferredStart().isAfter(freed.startsAt())
                        && !e.preferredEnd().isBefore(freed.endsAt()))
                .findFirst()
                .ifPresent(e -> waitingList.save(e.withStatus(WaitingListStatus.OFFERED)));
    }
}
