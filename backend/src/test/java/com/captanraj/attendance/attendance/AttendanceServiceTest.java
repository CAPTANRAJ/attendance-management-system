package com.captanraj.attendance.attendance;

import com.captanraj.attendance.common.ApiException;
import com.captanraj.attendance.member.MemberRequest;
import com.captanraj.attendance.member.MemberResponse;
import com.captanraj.attendance.member.MemberService;
import com.captanraj.attendance.user.Role;
import com.captanraj.attendance.user.User;
import com.captanraj.attendance.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class AttendanceServiceTest {

    @Autowired
    private AttendanceService attendanceService;
    @Autowired
    private MemberService memberService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private AttendanceRepository attendanceRepository;

    private User marker;
    private MemberResponse memberA;
    private MemberResponse memberB;

    @BeforeEach
    void setUp() {
        marker = userRepository.save(User.builder()
                .username("marker")
                .email("marker@example.com")
                .passwordHash("not-used-in-this-test")
                .role(Role.USER)
                .enabled(true)
                .build());
        memberA = memberService.create(new MemberRequest("M001", "Asha Rao", "asha@example.com", "1", "Alpha"));
        memberB = memberService.create(new MemberRequest("M002", "Bala Dev", "bala@example.com", "2", "Beta"));
    }

    private MarkEntry entry(MemberResponse m, AttendanceStatus s) {
        return new MarkEntry(m.id(), s, LocalTime.of(9, 0), LocalTime.of(17, 0), "");
    }

    @Test
    void markBulk_reMarkSameDay_updatesInsteadOfDuplicating() {
        LocalDate today = LocalDate.of(2026, 12, 10);
        attendanceService.markBulk(today, List.of(entry(memberA, AttendanceStatus.PRESENT)), marker);
        attendanceService.markBulk(today, List.of(entry(memberA, AttendanceStatus.ABSENT)), marker);

        assertThat(attendanceRepository.findByMemberIdAndDate(memberA.id(), today)).hasSize(1);
        assertThat(attendanceRepository.findByMemberIdAndDate(memberA.id(), today).get(0).getStatus())
                .isEqualTo(AttendanceStatus.ABSENT);
    }

    @Test
    void markBulk_inactiveMember_throws400AndSavesNothing() {
        memberService.deactivate(memberB.id());
        LocalDate today = LocalDate.of(2026, 12, 10);

        ApiException ex = assertThrows(ApiException.class, () ->
                attendanceService.markBulk(today, List.of(entry(memberB, AttendanceStatus.PRESENT)), marker));
        assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(attendanceRepository.findByMemberIdAndDate(memberB.id(), today)).isEmpty();
    }

    @Test
    void dashboard_zeroRecords_percentIsZero() {
        DashboardResponse d = attendanceService.dashboard(LocalDate.of(2026, 12, 10));

        assertThat(d.totalMembers()).isEqualTo(2);
        assertThat(d.attendancePercent()).isEqualTo(0.0);
        assertThat(d.perMember()).hasSize(2);
        assertThat(d.perMember()).allSatisfy(s -> assertThat(s.percent()).isEqualTo(0.0));
    }

    @Test
    void dashboard_todayCountsAndPercent() {
        LocalDate today = LocalDate.of(2026, 12, 10);
        attendanceService.markBulk(today, List.of(
                entry(memberA, AttendanceStatus.PRESENT),
                entry(memberB, AttendanceStatus.ABSENT)), marker);

        DashboardResponse d = attendanceService.dashboard(today);

        assertThat(d.todayCounts().get(AttendanceStatus.PRESENT)).isEqualTo(1L);
        assertThat(d.todayCounts().get(AttendanceStatus.ABSENT)).isEqualTo(1L);
        assertThat(d.attendancePercent()).isEqualTo(50.0);
    }

    @Test
    void report_filtersByStatusAndDateRange() {
        LocalDate d1 = LocalDate.of(2026, 12, 8);
        LocalDate d2 = LocalDate.of(2026, 12, 9);
        attendanceService.markBulk(d1, List.of(entry(memberA, AttendanceStatus.PRESENT)), marker);
        attendanceService.markBulk(d2, List.of(entry(memberA, AttendanceStatus.ABSENT)), marker);

        Page<AttendanceResponse> page = attendanceService.report(
                d1, d1, memberA.id(), AttendanceStatus.PRESENT, null, PageRequest.of(0, 10));

        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent().get(0).status()).isEqualTo(AttendanceStatus.PRESENT);
    }

    @Test
    void exportCsv_containsHeaderAndMarkedRow() {
        LocalDate today = LocalDate.of(2026, 12, 10);
        attendanceService.markBulk(today, List.of(entry(memberA, AttendanceStatus.LATE)), marker);

        String csv = attendanceService.exportCsv(today, today, null, null, null);

        assertThat(csv).startsWith("date,memberCode,memberName,group,status,checkIn,checkOut,notes");
        assertThat(csv).contains("2026-12-10,M001,Asha Rao,Alpha,LATE");
    }
}
