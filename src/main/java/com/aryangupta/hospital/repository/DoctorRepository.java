package com.aryangupta.hospital.repository;

import com.aryangupta.hospital.model.Doctor;
import java.util.List;
import java.util.Optional;

public interface DoctorRepository {
    Doctor save(Doctor doctor);
    Optional<Doctor> findById(long id);
    Optional<Doctor> findByEmail(String email);
    List<Doctor> findAll();
}
