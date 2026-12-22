package com.aryangupta.hospital.controller;

import com.aryangupta.hospital.dto.DoctorRequest;
import com.aryangupta.hospital.model.Doctor;
import com.aryangupta.hospital.service.DoctorService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {
    private final DoctorService service;
    public DoctorController(DoctorService service) { this.service = service; }

    @GetMapping
    public List<Doctor> search(@RequestParam(required = false) String q,
                               @RequestParam(required = false) Long departmentId,
                               @RequestParam(defaultValue = "true") boolean activeOnly) {
        return service.search(q, departmentId, activeOnly);
    }

    @GetMapping("/{id}")
    public Doctor get(@PathVariable long id) { return service.get(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Doctor create(@RequestBody DoctorRequest request) { return service.create(request); }
}
