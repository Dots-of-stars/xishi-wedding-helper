package com.xishi.helper.security;

import com.xishi.helper.dto.AuthSessionResult;
import com.xishi.helper.dto.LoginResponse;
import com.xishi.helper.entity.Member;
import com.xishi.helper.exception.BusinessException;
import com.xishi.helper.repository.MemberRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthTokenService {

    private final JwtService jwtService;
    private final MemberRepository memberRepository;

    public AuthTokenService(JwtService jwtService, MemberRepository memberRepository) {
        this.jwtService = jwtService;
        this.memberRepository = memberRepository;
    }

    @Transactional(readOnly = true)
    public AuthSessionResult createSession(Member member) {
        String accessToken = jwtService.generateAccessToken(member);
        String refreshToken = jwtService.generateRefreshToken(member);
        LoginResponse profile = new LoginResponse(
                accessToken,
                member.getUsername(),
                member.getRole(),
                member.getName(),
                member.getCustomRoleTitle(),
                jwtService.getAccessExpirationMs() / 1000);
        return new AuthSessionResult(
                profile,
                refreshToken,
                jwtService.getRefreshExpirationMs() / 1000);
    }

    @Transactional(readOnly = true)
    public AuthSessionResult refresh(String refreshToken) {
        try {
            Claims claims = jwtService.parseRefreshToken(refreshToken);
            Number memberIdClaim = claims.get("member_id", Number.class);
            Number versionClaim = claims.get("ver", Number.class);
            if (memberIdClaim == null || versionClaim == null) {
                throw new BusinessException(401, "登录已失效，请重新登录");
            }
            Member member = memberRepository.findById(memberIdClaim.longValue())
                    .orElseThrow(() -> new BusinessException(401, "登录已失效，请重新登录"));
            if (member.getTokenVersion() != versionClaim.longValue()) {
                throw new BusinessException(401, "登录已失效，请重新登录");
            }
            return createSession(member);
        } catch (JwtException | IllegalArgumentException exception) {
            throw new BusinessException(401, "登录已失效，请重新登录");
        }
    }

    @Transactional
    public void revokeAllTokens(String refreshToken) {
        try {
            Claims claims = jwtService.parseRefreshToken(refreshToken);
            Number memberIdClaim = claims.get("member_id", Number.class);
            if (memberIdClaim == null) {
                return;
            }
            memberRepository.findById(memberIdClaim.longValue()).ifPresent(member -> {
                member.setTokenVersion(member.getTokenVersion() + 1);
                memberRepository.save(member);
            });
        } catch (JwtException | IllegalArgumentException ignored) {
            // 无效 Cookie 在退出时直接清除即可。
        }
    }
}
