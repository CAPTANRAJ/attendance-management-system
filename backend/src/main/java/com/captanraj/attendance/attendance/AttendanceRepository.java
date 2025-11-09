package com.captanraj.attendance.attendance;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<AttendanceRecord, Long>, JpaSpecificationExecutor<AttendanceRecord> {

    List<AttendanceRecord> findByMemberIdAndDate(Long memberId, LocalDate date);

    List<AttendanceRecord> findByDate(LocalDate date);

    List<AttendanceRecord> findByMemberId(Long memberId);

    long countByMemberId(Long memberId);
}
