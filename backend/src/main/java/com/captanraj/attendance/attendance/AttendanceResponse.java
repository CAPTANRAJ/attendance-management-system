package com.captanraj.attendance.attendance;

import java.time.LocalDate;
import java.time.LocalTime;

public record AttendanceResponse(
        Long id,
        Long memberId,
        String memberCode,
        String memberName,
        String groupName,
        LocalDate date,
        AttendanceStatus status,
        LocalTime checkIn,
        LocalTime checkOut,
        String notes,
        String markedBy
) {

    public static AttendanceResponse from(AttendanceRecord r) {
        return new AttendanceResponse(
                r.getId(),
                r.getMember().getId(),
                r.getMember().getMemberCode(),
                r.getMember().getFullName(),
                r.getMember().getGroupName(),
                r.getDate(),
                r.getStatus(),
                r.getCheckIn(),
                r.getCheckOut(),
                r.getNotes(),
                r.getMarkedBy() == null ? null : r.getMarkedBy().getUsername());
    }
}
