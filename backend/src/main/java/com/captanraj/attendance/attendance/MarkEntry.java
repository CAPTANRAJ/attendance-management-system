package com.captanraj.attendance.attendance;

import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

public record MarkEntry(
        @NotNull(message = "memberId is required") Long memberId,
        @NotNull(message = "status is required") AttendanceStatus status,
        LocalTime checkIn,
        LocalTime checkOut,
        String notes
) {
}
