package com.aryangupta.hospital.service;

import com.aryangupta.hospital.dto.WaitingListRequest;
import com.aryangupta.hospital.model.WaitingListEntry;
import com.aryangupta.hospital.model.WaitingListStatus;
import com.aryangupta.hospital.repository.*;
import java.time.Clock;
import java.util.List;

public class WaitingListService {
    private final WaitingListRepository waitingList;
    private final PatientRepository patients;
    private final DoctorRepository doctors;
    private final DepartmentRepository departments;
    private final Clock clock;

    public WaitingListService(WaitingListRepository waitingList, PatientRepository patients,
                              DoctorRepository doctors, DepartmentRepository departments, Clock clock) {
        this.waitingList = waitingList; this.patients = patients; this.doctors = doctors;
        this.departments = departments; this.clock = clock;
    }

    public WaitingListEntry join(WaitingListRequest req) {
        patients.findById(req.patientId())
                .orElseThrow(() -> new NotFoundException("Patient " + req.patientId() + " not found"));
        if (req.doctorId() != null)
            doctors.findById(req.doctorId())
                    .orElseThrow(() -> new NotFoundException("Doctor " + req.doctorId() + " not found"));
        if (req.departmentId() != null)
            departments.findById(req.departmentId())
                    .orElseThrow(() -> new NotFoundException("Department " + req.departmentId() + " not found"));
        return waitingList.save(new WaitingListEntry(0, req.patientId(), req.doctorId(), req.departmentId(),
                req.preferredStart(), req.preferredEnd(), req.priority(),
                WaitingListStatus.WAITING, clock.instant()));
    }

    /** Queue order: priority first, then earliest joined. */
    public List<WaitingListEntry> queue() { return waitingList.findAll(); }

    public WaitingListEntry cancel(long id) {
        WaitingListEntry entry = waitingList.findById(id)
                .orElseThrow(() -> new NotFoundException("Waiting list entry " + id + " not found"));
        return waitingList.save(entry.withStatus(WaitingListStatus.CANCELLED));
    }
}
