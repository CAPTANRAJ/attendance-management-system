package com.captanraj.attendance.attendance;

import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

public record UpdateAttendanceRequest(
        @NotNull(message = "status is required") AttendanceStatus status,
        LocalTime checkIn,
        LocalTime checkOut,
        String notes
) {
}
