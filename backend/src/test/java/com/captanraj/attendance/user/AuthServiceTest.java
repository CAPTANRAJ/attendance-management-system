package com.captanraj.attendance.user;

import com.captanraj.attendance.common.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class AuthServiceTest {

    @Autowired
    private AuthService authService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void register_hashesPasswordAndAssignsUserRole() {
        UserResponse created = authService.register(
                new RegisterRequest("asha", "asha@example.com", "secret123"));

        assertThat(created.role()).isEqualTo("USER");
        User saved = userRepository.findByUsername("asha").orElseThrow();
        assertThat(saved.getPasswordHash()).isNotEqualTo("secret123");
        assertThat(passwordEncoder.matches("secret123", saved.getPasswordHash())).isTrue();
    }

    @Test
    void register_duplicateEmail_throws409() {
        authService.register(new RegisterRequest("asha", "dup@example.com", "secret123"));

        ApiException ex = assertThrows(ApiException.class, () ->
                authService.register(new RegisterRequest("bala", "dup@example.com", "secret123")));
        assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void login_correctCredentials_returnsToken() {
        authService.register(new RegisterRequest("asha", "asha@example.com", "secret123"));

        AuthResponse response = authService.login(new LoginRequest("asha", "secret123"));

        assertThat(response.token()).isNotBlank();
        assertThat(response.username()).isEqualTo("asha");
        assertThat(response.role()).isEqualTo("USER");
    }

    @Test
    void login_wrongPassword_throws401() {
        authService.register(new RegisterRequest("asha", "asha@example.com", "secret123"));

        ApiException ex = assertThrows(ApiException.class, () ->
                authService.login(new LoginRequest("asha", "wrong-password")));
        assertThat(ex.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
