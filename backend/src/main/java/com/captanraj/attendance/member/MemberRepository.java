package com.captanraj.attendance.member;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    Optional<Member> findByEmail(String email);

    Optional<Member> findByMemberCode(String memberCode);

    List<Member> findByActiveTrueOrderByFullNameAsc();

    List<Member> findAllByOrderByFullNameAsc();

    boolean existsByEmail(String email);

    boolean existsByMemberCode(String memberCode);
}
