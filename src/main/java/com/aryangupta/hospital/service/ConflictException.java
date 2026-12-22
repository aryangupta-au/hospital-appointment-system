package com.aryangupta.hospital.service;

/** Raised when a booking would overlap an existing scheduled appointment. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) { super(message); }
}
