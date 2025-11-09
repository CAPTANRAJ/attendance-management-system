package com.captanraj.attendance.config;

import com.captanraj.attendance.attendance.AttendanceService;
import com.captanraj.attendance.attendance.AttendanceStatus;
import com.captanraj.attendance.attendance.MarkEntry;
import com.captanraj.attendance.member.MemberRepository;
import com.captanraj.attendance.member.MemberRequest;
import com.captanraj.attendance.member.MemberResponse;
import com.captanraj.attendance.member.MemberService;
import com.captanraj.attendance.user.User;
import com.captanraj.attendance.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Populates an empty database with demo members and ~2 weeks of attendance
 * so the dashboard/reports are meaningful on first run. Idempotent:
 * does nothing when any member already exists. Enabled via
 * {@code app.seed.demo-data} (default true outside tests, env
 * {@code APP_SEED_DEMO_DATA=false} disables it).
 */
@Component
@RequiredArgsConstructor
@Transactional
public class DemoDataSeeder {

    private static final List<MemberRequest> DEMO_MEMBERS = List.of(
            new MemberRequest("M001", "Asha Rao", "asha@example.com", "9000000001", "Alpha"),
            new MemberRequest("M002", "Bala Dev", "bala@example.com", "9000000002", "Alpha"),
            new MemberRequest("M003", "Chandra Verma", "chandra@example.com", "9000000003", "Alpha"),
            new MemberRequest("M004", "Divya Nair", "divya@example.com", "9000000004", "Beta"),
            new MemberRequest("M005", "Ehan Khan", "ehan@example.com", "9000000005", "Beta"),
            new MemberRequest("M006", "Farah Iqbal", "farah@example.com", "9000000006", "Beta"),
            new MemberRequest("M007", "Gautam Singh", "gautam@example.com", "9000000007", "Gamma"),
            new MemberRequest("M008", "Hema Patel", "hema@example.com", "9000000008", "Gamma")
    );

    private static final int DAYS_TO_SEED = 14;

    private final MemberRepository memberRepository;
    private final MemberService memberService;
    private final AttendanceService attendanceService;
    private final UserRepository userRepository;

    @Value("${app.admin.username:admin}")
    private String adminUsername;

    public boolean seedIfEmpty() {
        if (memberRepository.count() > 0) {
            return false;
        }
        List<MemberResponse> members = new ArrayList<>();
        for (MemberRequest req : DEMO_MEMBERS) {
            members.add(memberService.create(req));
        }
        User marker = userRepository.findByUsername(adminUsername).orElse(null);

        LocalDate today = LocalDate.now();
        for (int daysAgo = DAYS_TO_SEED - 1; daysAgo >= 0; daysAgo--) {
            LocalDate date = today.minusDays(daysAgo);
            if (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
                continue;
            }
            List<MarkEntry> entries = new ArrayList<>();
            for (int i = 0; i < members.size(); i++) {
                entries.add(entryFor(members.get(i).id(), i, daysAgo));
            }
            attendanceService.markBulk(date, entries, marker);
        }
        return true;
    }

    private MarkEntry entryFor(Long memberId, int memberIndex, int daysAgo) {
        // Deterministic pattern: mostly PRESENT, a realistic mix of the rest.
        int slot = Math.floorMod(memberIndex * 7 + daysAgo * 3, 10);
        AttendanceStatus status = switch (slot) {
            case 0 -> AttendanceStatus.ABSENT;
            case 1 -> AttendanceStatus.LEAVE;
            case 2 -> AttendanceStatus.LATE;
            case 3 -> AttendanceStatus.HALF_DAY;
            default -> AttendanceStatus.PRESENT;
        };
        LocalTime checkIn = switch (status) {
            case ABSENT, LEAVE -> null;
            default -> LocalTime.of(9, 0);
        };
        LocalTime checkOut = switch (status) {
            case ABSENT, LEAVE -> null;
            case HALF_DAY -> LocalTime.of(13, 0);
            default -> LocalTime.of(17, 0);
        };
        String notes = status == AttendanceStatus.LEAVE ? "Planned leave" : "";
        return new MarkEntry(memberId, status, checkIn, checkOut, notes);
    }
}
