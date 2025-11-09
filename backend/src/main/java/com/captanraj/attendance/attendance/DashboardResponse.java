package com.captanraj.attendance.attendance;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record DashboardResponse(
        long totalMembers,
        LocalDate date,
        Map<AttendanceStatus, Long> todayCounts,
        double attendancePercent,
        List<MemberStat> perMember
) {

    public record MemberStat(
            Long memberId,
            String memberCode,
            String fullName,
            String groupName,
            long markedDays,
            long presentDays,
            double percent
    ) {
    }
}
