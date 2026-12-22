package com.aryangupta.hospital.controller;

import com.aryangupta.hospital.dto.PatientRequest;
import com.aryangupta.hospital.model.Patient;
import com.aryangupta.hospital.service.PatientService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/patients")
public class PatientController {
    private final PatientService service;
    public PatientController(PatientService service) { this.service = service; }

    @GetMapping
    public List<Patient> search(@RequestParam(required = false) String q) { return service.search(q); }

    @GetMapping("/{id}")
    public Patient get(@PathVariable long id) { return service.get(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Patient create(@RequestBody PatientRequest request) { return service.create(request); }
}
