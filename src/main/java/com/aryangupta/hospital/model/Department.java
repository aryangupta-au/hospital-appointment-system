package com.aryangupta.hospital.model;

import java.util.Objects;

public record Department(long id, String name, String description) {
    public Department {
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) throw new IllegalArgumentException("Department name must not be blank");
        description = description == null ? "" : description;
    }
}
