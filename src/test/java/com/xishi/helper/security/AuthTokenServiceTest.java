package com.xishi.helper.security;

import com.xishi.helper.TestMemberFactory;
import com.xishi.helper.dto.AuthSessionResult;
import com.xishi.helper.entity.Member;
import com.xishi.helper.repository.MemberRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthTokenServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @Test
    void refreshReturnsNewAccessTokenAndLogoutInvalidatesTokenVersion() {
        JwtService jwtService = new JwtService(
                "auth-session-test-secret-at-least-thirty-two-bytes-2026",
                60_000,
                120_000);
        AuthTokenService service = new AuthTokenService(jwtService, memberRepository);
        Member member = TestMemberFactory.member(7L, "sibling", "SIBLING", "二哥");

        AuthSessionResult login = service.createSession(member);
        when(memberRepository.findById(7L)).thenReturn(Optional.of(member));

        AuthSessionResult refreshed = service.refresh(login.refreshToken());

        assertNotEquals(login.profile().token(), refreshed.profile().token());
        assertEquals("refresh", jwtService.parseRefreshToken(refreshed.refreshToken())
                .get("token_use", String.class));

        service.revokeAllTokens(refreshed.refreshToken());

        assertEquals(2, member.getTokenVersion());
        verify(memberRepository).save(member);
    }
}
