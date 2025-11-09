package com.captanraj.attendance.attendance;

import com.captanraj.attendance.common.ApiException;
import com.captanraj.attendance.member.Member;
import com.captanraj.attendance.member.MemberRepository;
import com.captanraj.attendance.user.User;
import jakarta.persistence.criteria.Join;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class AttendanceService {

    private static final List<AttendanceStatus> PRESENT_LIKE =
            List.of(AttendanceStatus.PRESENT, AttendanceStatus.LATE, AttendanceStatus.HALF_DAY);

    private final AttendanceRepository attendanceRepository;
    private final MemberRepository memberRepository;

    public List<AttendanceResponse> markBulk(LocalDate date, List<MarkEntry> entries, User markedBy) {
        // Validate everything first: one bad entry saves nothing.
        List<Member> members = entries.stream()
                .map(e -> memberRepository.findById(e.memberId())
                        .orElseThrow(() -> ApiException.notFound("Member not found: " + e.memberId())))
                .toList();
        for (Member m : members) {
            if (!m.isActive()) {
                throw ApiException.badRequest("Cannot mark attendance for inactive member: " + m.getMemberCode());
            }
        }
        List<AttendanceResponse> saved = new java.util.ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            MarkEntry e = entries.get(i);
            Member member = members.get(i);
            AttendanceRecord record = attendanceRepository.findByMemberIdAndDate(member.getId(), date)
                    .stream().findFirst()
                    .orElseGet(() -> AttendanceRecord.builder()
                            .member(member)
                            .date(date)
                            .build());
            record.setStatus(e.status());
            record.setCheckIn(e.checkIn());
            record.setCheckOut(e.checkOut());
            record.setNotes(e.notes());
            if (markedBy != null) {
                record.setMarkedBy(markedBy);
            }
            saved.add(AttendanceResponse.from(attendanceRepository.save(record)));
        }
        return saved;
    }

    public AttendanceResponse update(Long id, AttendanceStatus status, LocalTime checkIn, LocalTime checkOut, String notes) {
        AttendanceRecord record = findEntity(id);
        record.setStatus(status);
        record.setCheckIn(checkIn);
        record.setCheckOut(checkOut);
        record.setNotes(notes);
        return AttendanceResponse.from(attendanceRepository.save(record));
    }

    public void delete(Long id) {
        attendanceRepository.delete(findEntity(id));
    }

    @Transactional(readOnly = true)
    public AttendanceRecord findEntity(Long id) {
        return attendanceRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Attendance record not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<AttendanceResponse> report(LocalDate from, LocalDate to, Long memberId,
                                           AttendanceStatus status, String group, Pageable pageable) {
        return attendanceRepository.findAll(spec(from, to, memberId, status, group), pageable)
                .map(AttendanceResponse::from);
    }

    @Transactional(readOnly = true)
    public String exportCsv(LocalDate from, LocalDate to, Long memberId, AttendanceStatus status, String group) {
        List<AttendanceRecord> rows = attendanceRepository.findAll(spec(from, to, memberId, status, group),
                org.springframework.data.domain.Sort.by("date").ascending().and(
                        org.springframework.data.domain.Sort.by("member.fullName").ascending()));
        StringBuilder sb = new StringBuilder("date,memberCode,memberName,group,status,checkIn,checkOut,notes\n");
        for (AttendanceRecord r : rows) {
            sb.append(csv(r.getDate()))
                    .append(',').append(csv(r.getMember().getMemberCode()))
                    .append(',').append(csv(r.getMember().getFullName()))
                    .append(',').append(csv(r.getMember().getGroupName()))
                    .append(',').append(csv(r.getStatus().name()))
                    .append(',').append(csv(r.getCheckIn() == null ? "" : r.getCheckIn().toString()))
                    .append(',').append(csv(r.getCheckOut() == null ? "" : r.getCheckOut().toString()))
                    .append(',').append(csv(r.getNotes()))
                    .append('\n');
        }
        return sb.toString();
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard(LocalDate date) {
        List<Member> active = memberRepository.findByActiveTrueOrderByFullNameAsc();
        List<AttendanceRecord> today = attendanceRepository.findByDate(date);

        Map<AttendanceStatus, Long> counts = new EnumMap<>(AttendanceStatus.class);
        for (AttendanceStatus s : AttendanceStatus.values()) {
            counts.put(s, 0L);
        }
        for (AttendanceRecord r : today) {
            counts.merge(r.getStatus(), 1L, Long::sum);
        }
        double percent = today.isEmpty() ? 0.0
                : round1(100.0 * today.stream().filter(r -> PRESENT_LIKE.contains(r.getStatus())).count() / today.size());

        List<DashboardResponse.MemberStat> perMember = active.stream().map(m -> {
            List<AttendanceRecord> all = attendanceRepository.findByMemberId(m.getId());
            long presentDays = all.stream().filter(r -> PRESENT_LIKE.contains(r.getStatus())).count();
            double p = all.isEmpty() ? 0.0 : round1(100.0 * presentDays / all.size());
            return new DashboardResponse.MemberStat(m.getId(), m.getMemberCode(), m.getFullName(),
                    m.getGroupName(), all.size(), presentDays, p);
        }).toList();

        return new DashboardResponse(active.size(), date, counts, percent, perMember);
    }

    private Specification<AttendanceRecord> spec(LocalDate from, LocalDate to, Long memberId,
                                                 AttendanceStatus status, String group) {
        return (root, query, cb) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("date"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("date"), to));
            }
            if (memberId != null) {
                predicates.add(cb.equal(root.get("member").get("id"), memberId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (group != null && !group.isBlank()) {
                Join<Object, Object> memberJoin = root.join("member");
                predicates.add(cb.equal(memberJoin.get("groupName"), group));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }

    private static String csv(Object value) {
        if (value == null) {
            return "";
        }
        String s = value.toString();
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
