package com.aryangupta.hospital.service;

import com.aryangupta.hospital.dto.PatientRequest;
import com.aryangupta.hospital.model.Patient;
import com.aryangupta.hospital.repository.PatientRepository;
import com.aryangupta.hospital.util.Validation;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

public class PatientService {
    private final PatientRepository patients;
    private final Clock clock;

    public PatientService(PatientRepository patients, Clock clock) {
        this.patients = patients; this.clock = clock;
    }

    public Patient create(PatientRequest req) {
        String email = Validation.requireEmail(req.email());
        if (patients.findByEmail(email).isPresent())
            throw new ConflictException("A patient with email " + email + " already exists");
        return patients.save(new Patient(0,
                Validation.requireText(req.firstName(), "firstName"),
                Validation.requireText(req.lastName(), "lastName"),
                email, Validation.requirePhone(req.phone()),
                Validation.requirePastDate(req.dateOfBirth(), "dateOfBirth", LocalDate.now(clock))));
    }

    public Patient get(long id) {
        return patients.findById(id).orElseThrow(() -> new NotFoundException("Patient " + id + " not found"));
    }

    public List<Patient> search(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return patients.findAll().stream()
                .filter(p -> q.isEmpty()
                        || p.fullName().toLowerCase(Locale.ROOT).contains(q)
                        || p.email().contains(q))
                .toList();
    }
}
