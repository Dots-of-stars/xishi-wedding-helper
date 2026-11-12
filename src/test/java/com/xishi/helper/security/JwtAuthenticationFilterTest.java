package com.xishi.helper.security;

import com.xishi.helper.TestMemberFactory;
import com.xishi.helper.entity.Member;
import com.xishi.helper.repository.MemberRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private MemberRepository memberRepository;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void tokenVersionMismatchInvalidatesExistingAccessToken() throws Exception {
        JwtService jwtService = jwtService();
        Member member = TestMemberFactory.member(5L, "sibling", "SIBLING", "二哥");
        String token = jwtService.generateAccessToken(member);
        member.setTokenVersion(2);
        when(memberRepository.findById(5L)).thenReturn(Optional.of(member));

        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, memberRepository);
        MockHttpServletRequest request = requestWithToken(token);
        filter.doFilter(request, new MockHttpServletResponse(), (ignoredRequest, ignoredResponse) -> {
        });

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void filterUsesLatestDatabaseRoleInsteadOfTokenClaims() throws Exception {
        JwtService jwtService = jwtService();
        Member member = TestMemberFactory.member(5L, "member", "SIBLING", "小华");
        String token = jwtService.generateAccessToken(member);
        member.setRole("FATHER");
        member.setName("爸爸");
        when(memberRepository.findById(5L)).thenReturn(Optional.of(member));

        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, memberRepository);
        filter.doFilter(requestWithToken(token), new MockHttpServletResponse(), (ignoredRequest, ignoredResponse) -> {
        });

        AuthenticatedMember principal = (AuthenticatedMember) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();
        assertEquals("FATHER", principal.role());
        assertEquals("爸爸", principal.displayName());
    }

    private JwtService jwtService() {
        return new JwtService(
                "filter-test-secret-with-at-least-thirty-two-bytes-2026",
                60_000,
                120_000);
    }

    private MockHttpServletRequest requestWithToken(String token) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        return request;
    }
}
