package com.xishi.helper.security;

import com.xishi.helper.dto.AuthSessionResult;
import com.xishi.helper.dto.LoginResponse;
import com.xishi.helper.entity.AuthRefreshToken;
import com.xishi.helper.entity.Member;
import com.xishi.helper.exception.BusinessException;
import com.xishi.helper.repository.AuthRefreshTokenRepository;
import com.xishi.helper.repository.MemberRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class AuthTokenService {

    private final JwtService jwtService;
    private final MemberRepository memberRepository;
    private final AuthRefreshTokenRepository refreshTokenRepository;

    public AuthTokenService(
            JwtService jwtService,
            MemberRepository memberRepository,
            AuthRefreshTokenRepository refreshTokenRepository) {
        this.jwtService = jwtService;
        this.memberRepository = memberRepository;
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Transactional
    public AuthSessionResult createSession(Member member) {
        return createSession(member, UUID.randomUUID().toString());
    }

    private AuthSessionResult createSession(Member member, String familyId) {
        String accessToken = jwtService.generateAccessToken(member);
        String refreshToken = jwtService.generateRefreshToken(member);
        persistRefreshToken(member, refreshToken, familyId);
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

    @Transactional(noRollbackFor = BusinessException.class)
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

            String tokenHash = hashToken(refreshToken);
            AuthRefreshToken stored = refreshTokenRepository
                    .findByTokenHashForUpdate(tokenHash)
                    .orElseThrow(() -> new BusinessException(401, "登录已失效，请重新登录"));
            if (!member.getId().equals(stored.getMemberId())) {
                throw new BusinessException(401, "登录已失效，请重新登录");
            }
            if (stored.getConsumedAt() != null || stored.getRevokedAt() != null) {
                rejectRefreshTokenReuse(member, stored.getFamilyId());
            }
            if (stored.getExpiresAt().isBefore(LocalDateTime.now())) {
                throw new BusinessException(401, "登录已失效，请重新登录");
            }

            AuthSessionResult rotated = createSession(member, stored.getFamilyId());
            stored.setConsumedAt(LocalDateTime.now());
            stored.setReplacedByHash(hashToken(rotated.refreshToken()));
            refreshTokenRepository.save(stored);
            return rotated;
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
                refreshTokenRepository.revokeAllForMember(
                        member.getId(),
                        LocalDateTime.now());
            });
        } catch (JwtException | IllegalArgumentException ignored) {
            // 无效 Cookie 在退出时直接清除即可。
        }
    }

    private void persistRefreshToken(Member member, String refreshToken, String familyId) {
        AuthRefreshToken stored = new AuthRefreshToken();
        stored.setTokenHash(hashToken(refreshToken));
        stored.setMemberId(member.getId());
        stored.setFamilyId(familyId);
        stored.setExpiresAt(LocalDateTime.now().plusSeconds(
                jwtService.getRefreshExpirationMs() / 1000));
        stored.setCreatedAt(LocalDateTime.now());
        refreshTokenRepository.save(stored);
    }

    private void rejectRefreshTokenReuse(Member member, String familyId) {
        refreshTokenRepository.revokeFamily(familyId, LocalDateTime.now());
        member.setTokenVersion(member.getTokenVersion() + 1);
        memberRepository.save(member);
        throw new BusinessException(401, "登录已失效，请重新登录");
    }

    private String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 不可用", exception);
        }
    }
}
