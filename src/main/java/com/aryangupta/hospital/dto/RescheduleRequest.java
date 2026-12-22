package com.aryangupta.hospital.dto;

import java.time.Instant;

public record RescheduleRequest(Instant startsAt, Instant endsAt) {}
