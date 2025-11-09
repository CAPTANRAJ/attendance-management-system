package com.captanraj.attendance;

import com.captanraj.attendance.security.JwtService;
import com.captanraj.attendance.user.Role;
import com.captanraj.attendance.user.User;
import com.captanraj.attendance.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.containsString;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiSecurityTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtService jwtService;

    private String adminToken;
    private String userToken;

    @BeforeEach
    void setUp() {
        User admin = userRepository.save(User.builder()
                .username("boss").email("boss@example.com")
                .passwordHash(passwordEncoder.encode("admin123"))
                .role(Role.ADMIN).enabled(true).build());
        User user = userRepository.save(User.builder()
                .username("clerk").email("clerk@example.com")
                .passwordHash(passwordEncoder.encode("user1234"))
                .role(Role.USER).enabled(true).build());
        adminToken = jwtService.generate(admin);
        userToken = jwtService.generate(user);
    }

    @Test
    void noToken_getMembers_is401() throws Exception {
        mockMvc.perform(get("/api/members"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void userToken_postMembers_is403() throws Exception {
        mockMvc.perform(post("/api/members")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"memberCode":"M100","fullName":"New Person","email":"new@example.com","phone":"9","groupName":"Alpha"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminToken_postThenGetMembers_is201AndListed() throws Exception {
        mockMvc.perform(post("/api/members")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"memberCode":"M001","fullName":"Asha Rao","email":"asha@example.com","phone":"9","groupName":"Alpha"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.memberCode").value("M001"));

        mockMvc.perform(get("/api/members").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("asha@example.com"));
    }

    @Test
    void login_wrongPassword_is401() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"clerk","password":"wrong-password"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void adminMarkDashboardReportAndCsvFlow() throws Exception {
        String memberJson = mockMvc.perform(post("/api/members")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"memberCode":"M009","fullName":"Zed Lee","email":"zed@example.com","phone":"1","groupName":"Beta"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long memberId = new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(memberJson).get("id").asLong();

        mockMvc.perform(post("/api/attendance/mark")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date":"2026-12-10","entries":[{"memberId":%d,"status":"PRESENT","checkIn":"09:00:00","checkOut":"17:00:00","notes":""}]}
                                """.formatted(memberId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("PRESENT"));

        mockMvc.perform(get("/api/dashboard").queryParam("date", "2026-12-10")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMembers").value(1))
                .andExpect(jsonPath("$.attendancePercent").value(100.0));

        mockMvc.perform(get("/api/attendance/export.csv")
                        .queryParam("from", "2026-12-10").queryParam("to", "2026-12-10")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(header().string("Content-Disposition", containsString("attendance.csv")))
                .andExpect(content().string(containsString("M009,Zed Lee,Beta,PRESENT")));
    }

    @Test
    void userToken_deleteAttendance_is403() throws Exception {
        mockMvc.perform(delete("/api/attendance/1")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
    }
}
