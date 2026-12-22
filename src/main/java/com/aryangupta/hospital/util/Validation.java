package com.aryangupta.hospital.util;

import java.time.LocalDate;
import java.util.regex.Pattern;

/** Framework-free input validation shared by services and controllers. */
public final class Validation {
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE = Pattern.compile("^[+0-9][0-9 ()-]{6,19}$");

    private Validation() {}

    public static String requireText(String value, String field) {
        if (value == null || value.isBlank())
            throw new IllegalArgumentException(field + " must not be blank");
        return value.trim();
    }
    public static String requireEmail(String value) {
        String email = requireText(value, "email").toLowerCase();
        if (!EMAIL.matcher(email).matches())
            throw new IllegalArgumentException("email is not a valid address");
        return email;
    }
    public static String requirePhone(String value) {
        String phone = requireText(value, "phone");
        if (!PHONE.matcher(phone).matches())
            throw new IllegalArgumentException("phone is not a valid number");
        return phone;
    }
    public static LocalDate requirePastDate(LocalDate value, String field, LocalDate today) {
        if (value == null) throw new IllegalArgumentException(field + " is required");
        if (!value.isBefore(today)) throw new IllegalArgumentException(field + " must be in the past");
        return value;
    }
}
