package com.aryangupta.hospital.repository;

import com.aryangupta.hospital.model.Patient;
import java.util.List;
import java.util.Optional;

public interface PatientRepository {
    Patient save(Patient patient);
    Optional<Patient> findById(long id);
    Optional<Patient> findByEmail(String email);
    List<Patient> findAll();
}
