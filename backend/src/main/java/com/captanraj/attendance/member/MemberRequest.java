package com.captanraj.attendance.member;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record MemberRequest(
        @NotBlank(message = "member code is required") String memberCode,
        @NotBlank(message = "full name is required") String fullName,
        @NotBlank(message = "email is required") @Email(message = "email must be valid") String email,
        String phone,
        String groupName
) {
}
