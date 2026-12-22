package com.aryangupta.hospital.controller;

import com.aryangupta.hospital.dto.*;
import com.aryangupta.hospital.model.AppointmentSlot;
import com.aryangupta.hospital.model.AppointmentStatus;
import com.aryangupta.hospital.service.AppointmentService;
import java.time.*;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {
    private final AppointmentService service;
    public AppointmentController(AppointmentService service) { this.service = service; }

    @GetMapping
    public List<AppointmentResponse> search(@RequestParam(required = false) Long doctorId,
                                            @RequestParam(required = false) Long patientId,
                                            @RequestParam(required = false) AppointmentStatus status) {
        return service.search(doctorId, patientId, status, null, null)
                .stream().map(AppointmentResponse::from).toList();
    }

    @GetMapping("/{id}")
    public AppointmentResponse get(@PathVariable long id) {
        return AppointmentResponse.from(service.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentResponse book(@RequestBody AppointmentRequest request) {
        return AppointmentResponse.from(service.book(request));
    }

    @PostMapping("/{id}/cancel")
    public AppointmentResponse cancel(@PathVariable long id) {
        return AppointmentResponse.from(service.cancel(id));
    }

    @PostMapping("/{id}/reschedule")
    public AppointmentResponse reschedule(@PathVariable long id, @RequestBody RescheduleRequest request) {
        return AppointmentResponse.from(service.reschedule(id, request.startsAt(), request.endsAt()));
    }

    /** Example: GET /api/appointments/slots?doctorId=1&day=2027-01-15&zone=Australia/Melbourne */
    @GetMapping("/slots")
    public List<AppointmentSlot> slots(@RequestParam long doctorId,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day,
                                       @RequestParam(defaultValue = "Australia/Melbourne") String zone,
                                       @RequestParam(defaultValue = "30") long slotMinutes) {
        return service.slotsForDay(doctorId, day, ZoneId.of(zone),
                LocalTime.of(9, 0), LocalTime.of(17, 0), Duration.ofMinutes(slotMinutes));
    }
}
