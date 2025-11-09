package com.captanraj.attendance.config;

import com.captanraj.attendance.attendance.AttendanceRepository;
import com.captanraj.attendance.attendance.AttendanceService;
import com.captanraj.attendance.attendance.DashboardResponse;
import com.captanraj.attendance.member.MemberRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class DemoDataSeederTest {

    @Autowired
    private DemoDataSeeder demoDataSeeder;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private AttendanceRepository attendanceRepository;
    @Autowired
    private AttendanceService attendanceService;

    @Test
    void seedIfEmpty_createsDemoMembersAndAttendance() {
        boolean seeded = demoDataSeeder.seedIfEmpty();

        assertThat(seeded).isTrue();
        assertThat(memberRepository.findByActiveTrueOrderByFullNameAsc()).hasSize(8);
        assertThat(attendanceRepository.count()).isGreaterThanOrEqualTo(80);

        LocalDate latest = LocalDate.now();
        while (latest.getDayOfWeek() == DayOfWeek.SUNDAY) {
            latest = latest.minusDays(1);
        }
        DashboardResponse dashboard = attendanceService.dashboard(latest);
        assertThat(dashboard.totalMembers()).isEqualTo(8);
        assertThat(dashboard.attendancePercent()).isGreaterThan(0.0);
    }

    @Test
    void seedIfEmpty_isIdempotent_secondCallAddsNothing() {
        assertThat(demoDataSeeder.seedIfEmpty()).isTrue();
        long members = memberRepository.count();
        long records = attendanceRepository.count();

        assertThat(demoDataSeeder.seedIfEmpty()).isFalse();
        assertThat(memberRepository.count()).isEqualTo(members);
        assertThat(attendanceRepository.count()).isEqualTo(records);
    }
}
