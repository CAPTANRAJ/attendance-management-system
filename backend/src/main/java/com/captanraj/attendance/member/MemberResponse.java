package com.captanraj.attendance.member;

public record MemberResponse(
        Long id,
        String memberCode,
        String fullName,
        String email,
        String phone,
        String groupName,
        boolean active
) {

    public static MemberResponse from(Member m) {
        return new MemberResponse(m.getId(), m.getMemberCode(), m.getFullName(), m.getEmail(),
                m.getPhone(), m.getGroupName(), m.isActive());
    }
}
