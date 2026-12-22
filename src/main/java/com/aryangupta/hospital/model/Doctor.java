package com.aryangupta.hospital.model;

import java.util.Objects;

public record Doctor(long id, String fullName, long departmentId, String specialisation,
                     String email, String phone, boolean active) {
    public Doctor {
        Objects.requireNonNull(fullName, "fullName");
        Objects.requireNonNull(specialisation, "specialisation");
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(phone, "phone");
        if (fullName.isBlank()) throw new IllegalArgumentException("Doctor name must not be blank");
    }
    public Doctor withId(long newId) {
        return new Doctor(newId, fullName, departmentId, specialisation, email, phone, active);
    }
}
