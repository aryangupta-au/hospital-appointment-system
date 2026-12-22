package com.aryangupta.hospital.repository;

import com.aryangupta.hospital.model.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe in-memory repositories for local runs and tests.
 * In production these interfaces are backed by PostgreSQL (see db/schema.sql);
 * the exclusion constraint there enforces the same no-overlap rule in the database.
 */
public final class InMemoryRepositories {
    private InMemoryRepositories() {}

    public static class Departments implements DepartmentRepository {
        private final Map<Long, Department> store = new ConcurrentHashMap<>();
        private final AtomicLong ids = new AtomicLong();
        public Department save(Department d) {
            long id = d.id() == 0 ? ids.incrementAndGet() : d.id();
            ids.accumulateAndGet(id, Math::max);
            Department saved = new Department(id, d.name(), d.description());
            store.put(id, saved); return saved;
        }
        public Optional<Department> findById(long id) { return Optional.ofNullable(store.get(id)); }
        public List<Department> findAll() { return store.values().stream().sorted(Comparator.comparingLong(Department::id)).toList(); }
    }

    public static class Doctors implements DoctorRepository {
        private final Map<Long, Doctor> store = new ConcurrentHashMap<>();
        private final AtomicLong ids = new AtomicLong();
        public Doctor save(Doctor d) {
            long id = d.id() == 0 ? ids.incrementAndGet() : d.id();
            ids.accumulateAndGet(id, Math::max);
            Doctor saved = d.withId(id); store.put(id, saved); return saved;
        }
        public Optional<Doctor> findById(long id) { return Optional.ofNullable(store.get(id)); }
        public Optional<Doctor> findByEmail(String email) {
            return store.values().stream().filter(d -> d.email().equalsIgnoreCase(email)).findFirst();
        }
        public List<Doctor> findAll() { return store.values().stream().sorted(Comparator.comparingLong(Doctor::id)).toList(); }
    }

    public static class Patients implements PatientRepository {
        private final Map<Long, Patient> store = new ConcurrentHashMap<>();
        private final AtomicLong ids = new AtomicLong();
        public Patient save(Patient p) {
            long id = p.id() == 0 ? ids.incrementAndGet() : p.id();
            ids.accumulateAndGet(id, Math::max);
            Patient saved = p.withId(id); store.put(id, saved); return saved;
        }
        public Optional<Patient> findById(long id) { return Optional.ofNullable(store.get(id)); }
        public Optional<Patient> findByEmail(String email) {
            return store.values().stream().filter(p -> p.email().equalsIgnoreCase(email)).findFirst();
        }
        public List<Patient> findAll() { return store.values().stream().sorted(Comparator.comparingLong(Patient::id)).toList(); }
    }

    public static class Appointments implements AppointmentRepository {
        private final Map<Long, Appointment> store = new ConcurrentHashMap<>();
        private final AtomicLong ids = new AtomicLong();
        public Appointment save(Appointment a) {
            long id = a.id() == 0 ? ids.incrementAndGet() : a.id();
            ids.accumulateAndGet(id, Math::max);
            Appointment saved = a.withId(id); store.put(id, saved); return saved;
        }
        public Optional<Appointment> findById(long id) { return Optional.ofNullable(store.get(id)); }
        public List<Appointment> findAll() {
            return store.values().stream().sorted(Comparator.comparing(Appointment::startsAt)).toList();
        }
        public List<Appointment> findByDoctorId(long doctorId) {
            return findAll().stream().filter(a -> a.doctorId() == doctorId).toList();
        }
        public List<Appointment> findByPatientId(long patientId) {
            return findAll().stream().filter(a -> a.patientId() == patientId).toList();
        }
    }

    public static class WaitingList implements WaitingListRepository {
        private final Map<Long, WaitingListEntry> store = new ConcurrentHashMap<>();
        private final AtomicLong ids = new AtomicLong();
        public WaitingListEntry save(WaitingListEntry e) {
            long id = e.id() == 0 ? ids.incrementAndGet() : e.id();
            ids.accumulateAndGet(id, Math::max);
            WaitingListEntry saved = e.withId(id); store.put(id, saved); return saved;
        }
        public Optional<WaitingListEntry> findById(long id) { return Optional.ofNullable(store.get(id)); }
        public List<WaitingListEntry> findAll() {
            return store.values().stream()
                    .sorted(Comparator.comparingInt(WaitingListEntry::priority).reversed()
                            .thenComparing(WaitingListEntry::createdAt))
                    .toList();
        }
    }
}
