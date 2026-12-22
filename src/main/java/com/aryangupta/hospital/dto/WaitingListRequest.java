package com.aryangupta.hospital.dto;

import java.time.Instant;

public record WaitingListRequest(long patientId, Long doctorId, Long departmentId,
                                 Instant preferredStart, Instant preferredEnd, int priority) {}
