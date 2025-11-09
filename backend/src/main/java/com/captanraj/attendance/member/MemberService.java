package com.captanraj.attendance.member;

import com.captanraj.attendance.common.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class MemberService {

    private final MemberRepository memberRepository;

    public MemberResponse create(MemberRequest req) {
        if (memberRepository.existsByEmail(req.email())) {
            throw ApiException.conflict("Member with email already exists: " + req.email());
        }
        if (memberRepository.existsByMemberCode(req.memberCode())) {
            throw ApiException.conflict("Member with code already exists: " + req.memberCode());
        }
        Member saved = memberRepository.save(Member.builder()
                .memberCode(req.memberCode())
                .fullName(req.fullName())
                .email(req.email())
                .phone(req.phone())
                .groupName(req.groupName())
                .active(true)
                .build());
        return MemberResponse.from(saved);
    }

    public MemberResponse update(Long id, MemberRequest req) {
        Member member = findEntity(id);
        memberRepository.findByEmail(req.email())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> { throw ApiException.conflict("Member with email already exists: " + req.email()); });
        memberRepository.findByMemberCode(req.memberCode())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> { throw ApiException.conflict("Member with code already exists: " + req.memberCode()); });
        member.setMemberCode(req.memberCode());
        member.setFullName(req.fullName());
        member.setEmail(req.email());
        member.setPhone(req.phone());
        member.setGroupName(req.groupName());
        return MemberResponse.from(memberRepository.save(member));
    }

    public MemberResponse deactivate(Long id) {
        Member member = findEntity(id);
        member.setActive(false);
        return MemberResponse.from(memberRepository.save(member));
    }

    @Transactional(readOnly = true)
    public MemberResponse findById(Long id) {
        return MemberResponse.from(findEntity(id));
    }

    @Transactional(readOnly = true)
    public Member findEntity(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Member not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> findActive() {
        return memberRepository.findByActiveTrueOrderByFullNameAsc().stream()
                .map(MemberResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> findAll() {
        return memberRepository.findAllByOrderByFullNameAsc().stream()
                .map(MemberResponse::from).toList();
    }
}
