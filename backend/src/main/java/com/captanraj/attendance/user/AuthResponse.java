package com.captanraj.attendance.user;

public record AuthResponse(
        String token,
        String username,
        String role
) {
}
