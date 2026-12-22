package com.aryangupta.hospital.config;

import com.aryangupta.hospital.model.*;
import com.aryangupta.hospital.repository.*;
import java.time.LocalDate;

/** Fictional sample data for local development and demos. No real people. */
public final class SeedData {
    private SeedData() {}

    public static void load(DepartmentRepository departments, DoctorRepository doctors,
                            PatientRepository patients) {
        Department cardiology = departments.save(new Department(0, "Cardiology", "Heart and cardiovascular care"));
        Department paediatrics = departments.save(new Department(0, "Paediatrics", "Children and adolescent health"));
        Department orthopaedics = departments.save(new Department(0, "Orthopaedics", "Bones, joints and sports injuries"));
        departments.save(new Department(0, "General Medicine", "General consultations and referrals"));

        doctors.save(new Doctor(0, "Dr Maya Chen (fictional)", cardiology.id(), "Cardiologist",
                "maya.chen@example.invalid", "+61 400 000 001", true));
        doctors.save(new Doctor(0, "Dr Liam Walker (fictional)", paediatrics.id(), "Paediatrician",
                "liam.walker@example.invalid", "+61 400 000 002", true));
        doctors.save(new Doctor(0, "Dr Sofia Rossi (fictional)", orthopaedics.id(), "Orthopaedic Surgeon",
                "sofia.rossi@example.invalid", "+61 400 000 003", true));

        patients.save(new Patient(0, "Ava", "Example", "ava.example@example.invalid",
                "+61 400 000 101", LocalDate.of(1992, 4, 12)));
        patients.save(new Patient(0, "Noah", "Sample", "noah.sample@example.invalid",
                "+61 400 000 102", LocalDate.of(1988, 9, 3)));
    }
}
