package com.xishi.helper.security;

import com.xishi.helper.dto.LoginResponse;
import com.xishi.helper.entity.Member;
import org.springframework.stereotype.Service;

@Service
public class AuthTokenService {

    private final JwtService jwtService;

    public AuthTokenService(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    public LoginResponse createLoginResponse(Member member) {
        String token = jwtService.generateToken(
                member.getId(),
                member.getUsername(),
                member.getRole(),
                member.getName(),
                member.getCustomRoleTitle());
        return new LoginResponse(
                token,
                member.getUsername(),
                member.getRole(),
                member.getName(),
                member.getCustomRoleTitle(),
                jwtService.getExpirationMs());
    }
}
