package com.xishi.helper.controller;

import com.xishi.helper.dto.LoginRequest;
import com.xishi.helper.repository.MemberRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final MemberRepository memberRepository;

    public AuthController(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    @PostMapping("/login")
    public ResponseEntity<Void> login(@RequestBody(required = false) LoginRequest request) {
        if (request == null || isBlank(request.role()) || request.password() == null) {
            return ResponseEntity.status(401).build();
        }

        String normalizedRole = request.role().trim().toUpperCase(Locale.ROOT);
        boolean authenticated = memberRepository
                .findByRoleAndPassword(normalizedRole, request.password())
                .isPresent();

        return authenticated
                ? ResponseEntity.ok().build()
                : ResponseEntity.status(401).build();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
