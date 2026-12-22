package com.aryangupta.hospital.dto;

public record DoctorRequest(String fullName, long departmentId, String specialisation,
                            String email, String phone) {}
