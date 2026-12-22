package com.aryangupta.hospital.service;

import com.aryangupta.hospital.dto.DoctorRequest;
import com.aryangupta.hospital.model.Doctor;
import com.aryangupta.hospital.repository.DepartmentRepository;
import com.aryangupta.hospital.repository.DoctorRepository;
import com.aryangupta.hospital.util.Validation;
import java.util.List;
import java.util.Locale;

public class DoctorService {
    private final DoctorRepository doctors;
    private final DepartmentRepository departments;

    public DoctorService(DoctorRepository doctors, DepartmentRepository departments) {
        this.doctors = doctors; this.departments = departments;
    }

    public Doctor create(DoctorRequest req) {
        departments.findById(req.departmentId())
                .orElseThrow(() -> new NotFoundException("Department " + req.departmentId() + " not found"));
        String email = Validation.requireEmail(req.email());
        if (doctors.findByEmail(email).isPresent())
            throw new ConflictException("A doctor with email " + email + " already exists");
        return doctors.save(new Doctor(0, Validation.requireText(req.fullName(), "fullName"),
                req.departmentId(), Validation.requireText(req.specialisation(), "specialisation"),
                email, Validation.requirePhone(req.phone()), true));
    }

    public Doctor get(long id) {
        return doctors.findById(id).orElseThrow(() -> new NotFoundException("Doctor " + id + " not found"));
    }

    /** Search by name/specialisation text and/or filter by department. Null/blank means no filter. */
    public List<Doctor> search(String query, Long departmentId, boolean activeOnly) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return doctors.findAll().stream()
                .filter(d -> !activeOnly || d.active())
                .filter(d -> departmentId == null || d.departmentId() == departmentId)
                .filter(d -> q.isEmpty()
                        || d.fullName().toLowerCase(Locale.ROOT).contains(q)
                        || d.specialisation().toLowerCase(Locale.ROOT).contains(q))
                .toList();
    }
}
