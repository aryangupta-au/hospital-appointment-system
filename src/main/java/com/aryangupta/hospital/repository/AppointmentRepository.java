package com.aryangupta.hospital.repository;

import com.aryangupta.hospital.model.Appointment;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository {
    Appointment save(Appointment appointment);
    Optional<Appointment> findById(long id);
    List<Appointment> findAll();
    List<Appointment> findByDoctorId(long doctorId);
    List<Appointment> findByPatientId(long patientId);
}
