package com.captanraj.attendance.member;

import com.captanraj.attendance.common.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class MemberServiceTest {

    @Autowired
    private MemberService memberService;

    private MemberRequest request(String code, String email) {
        return new MemberRequest(code, "Asha Rao", email, "9000000001", "Team Alpha");
    }

    @Test
    void createMember_savesActiveMember() {
        MemberResponse saved = memberService.create(request("M001", "asha@example.com"));

        assertThat(saved.id()).isNotNull();
        assertThat(saved.active()).isTrue();
        assertThat(saved.memberCode()).isEqualTo("M001");
        assertThat(memberService.findActive()).extracting(MemberResponse::memberCode).contains("M001");
    }

    @Test
    void createMember_duplicateEmail_throws409() {
        memberService.create(request("M001", "dup@example.com"));

        ApiException ex = assertThrows(ApiException.class,
                () -> memberService.create(request("M002", "dup@example.com")));
        assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void createMember_duplicateCode_throws409() {
        memberService.create(request("M001", "one@example.com"));

        ApiException ex = assertThrows(ApiException.class,
                () -> memberService.create(request("M001", "two@example.com")));
        assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void deactivate_excludesMemberFromActiveList() {
        MemberResponse saved = memberService.create(request("M001", "asha@example.com"));

        memberService.deactivate(saved.id());

        assertThat(memberService.findActive()).isEmpty();
        assertThat(memberService.findById(saved.id()).active()).isFalse();
    }
}
