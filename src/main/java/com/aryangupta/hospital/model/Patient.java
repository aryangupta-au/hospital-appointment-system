package com.aryangupta.hospital.model;

import java.time.LocalDate;
import java.util.Objects;

public record Patient(long id, String firstName, String lastName, String email,
                      String phone, LocalDate dateOfBirth) {
    public Patient {
        Objects.requireNonNull(firstName, "firstName");
        Objects.requireNonNull(lastName, "lastName");
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(phone, "phone");
        Objects.requireNonNull(dateOfBirth, "dateOfBirth");
    }
    public String fullName() { return firstName + " " + lastName; }
    public Patient withId(long newId) {
        return new Patient(newId, firstName, lastName, email, phone, dateOfBirth);
    }
}
