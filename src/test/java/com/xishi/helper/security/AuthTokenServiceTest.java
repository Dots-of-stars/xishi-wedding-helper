package com.xishi.helper.security;

import com.xishi.helper.TestMemberFactory;
import com.xishi.helper.dto.AuthSessionResult;
import com.xishi.helper.entity.AuthRefreshToken;
import com.xishi.helper.entity.Member;
import com.xishi.helper.exception.BusinessException;
import com.xishi.helper.repository.AuthRefreshTokenRepository;
import com.xishi.helper.repository.MemberRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthTokenServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private AuthRefreshTokenRepository refreshTokenRepository;

    @Test
    void refreshRotatesTokenAndLogoutInvalidatesTokenVersion() {
        JwtService jwtService = new JwtService(
                "auth-session-test-secret-at-least-thirty-two-bytes-2026",
                60_000,
                120_000);
        AuthTokenService service = service(jwtService);
        Member member = TestMemberFactory.member(7L, "sibling", "SIBLING", "二哥");

        AuthSessionResult login = service.createSession(member);
        when(memberRepository.findById(7L)).thenReturn(Optional.of(member));
        AuthRefreshToken stored = storedToken(member);
        when(refreshTokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.of(stored));
        when(refreshTokenRepository.save(org.mockito.ArgumentMatchers.any(AuthRefreshToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AuthSessionResult refreshed = service.refresh(login.refreshToken());

        assertNotEquals(login.profile().token(), refreshed.profile().token());
        assertNotEquals(login.refreshToken(), refreshed.refreshToken());
        assertEquals("refresh", jwtService.parseRefreshToken(refreshed.refreshToken())
                .get("token_use", String.class));
        assertNotNull(stored.getConsumedAt());
        assertNotNull(stored.getReplacedByHash());

        service.revokeAllTokens(refreshed.refreshToken());

        assertEquals(2, member.getTokenVersion());
        verify(memberRepository).save(member);
        verify(refreshTokenRepository).revokeAllForMember(
                org.mockito.ArgumentMatchers.eq(7L),
                org.mockito.ArgumentMatchers.any(LocalDateTime.class));
    }

    @Test
    void reusedRefreshTokenRevokesFamilyAndAccessTokens() {
        JwtService jwtService = new JwtService(
                "auth-session-test-secret-at-least-thirty-two-bytes-2026",
                60_000,
                120_000);
        AuthTokenService service = service(jwtService);
        Member member = TestMemberFactory.member(7L, "sibling", "SIBLING", "二哥");
        String refreshToken = jwtService.generateRefreshToken(member);
        AuthRefreshToken consumed = storedToken(member);
        consumed.setConsumedAt(LocalDateTime.now().minusSeconds(1));

        when(memberRepository.findById(7L)).thenReturn(Optional.of(member));
        when(refreshTokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.of(consumed));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.refresh(refreshToken));

        assertEquals(401, exception.getCode());
        assertEquals(2, member.getTokenVersion());
        verify(refreshTokenRepository).revokeFamily(
                org.mockito.ArgumentMatchers.eq(consumed.getFamilyId()),
                org.mockito.ArgumentMatchers.any(LocalDateTime.class));
        verify(memberRepository).save(member);
    }

    private AuthTokenService service(JwtService jwtService) {
        return new AuthTokenService(
                jwtService,
                memberRepository,
                refreshTokenRepository);
    }

    private AuthRefreshToken storedToken(Member member) {
        AuthRefreshToken stored = new AuthRefreshToken();
        stored.setMemberId(member.getId());
        stored.setFamilyId("family-1");
        stored.setTokenHash("hashed-token");
        stored.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        stored.setCreatedAt(LocalDateTime.now());
        return stored;
    }
}
