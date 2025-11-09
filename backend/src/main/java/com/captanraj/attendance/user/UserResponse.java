package com.captanraj.attendance.user;

public record UserResponse(
        Long id,
        String username,
        String email,
        String role,
        boolean enabled
) {

    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getEmail(),
                u.getRole() == null ? null : u.getRole().name(), u.isEnabled());
    }
}
