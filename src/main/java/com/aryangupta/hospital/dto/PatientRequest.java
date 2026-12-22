package com.aryangupta.hospital.dto;

import java.time.LocalDate;

public record PatientRequest(String firstName, String lastName, String email,
                             String phone, LocalDate dateOfBirth) {}
