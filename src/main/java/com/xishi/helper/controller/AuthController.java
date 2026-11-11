package com.xishi.helper.controller;

import com.xishi.helper.dto.LoginRequest;
import com.xishi.helper.dto.LoginResponse;
import com.xishi.helper.dto.RegisterRequest;
import com.xishi.helper.entity.Member;
import com.xishi.helper.exception.BusinessException;
import com.xishi.helper.repository.MemberRepository;
import com.xishi.helper.security.AuthTokenService;
import com.xishi.helper.sms.SmsPurpose;
import com.xishi.helper.sms.SmsVerificationService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;
import java.util.Set;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Set<String> REGISTERABLE_ROLES = Set.of(
            "GROOM",
            "BRIDE",
            "FATHER",
            "MOTHER",
            "SIBLING",
            "HOST"
    );

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthTokenService authTokenService;
    private final SmsVerificationService smsVerificationService;

    public AuthController(
            MemberRepository memberRepository,
            PasswordEncoder passwordEncoder,
            AuthTokenService authTokenService,
            SmsVerificationService smsVerificationService) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
        this.authTokenService = authTokenService;
        this.smsVerificationService = smsVerificationService;
    }

    @PostMapping("/register")
    @Transactional
    public ResponseEntity<LoginResponse> register(@Valid @RequestBody RegisterRequest request) {
        String username = normalizeUsername(request.username());
        String requestedRole = normalizeRole(request.role());
        String displayName = request.displayName().trim();
        String phone = SmsVerificationService.normalizePhone(request.phone());
        String customRole = request.customRole() == null ? null : request.customRole().trim();
        boolean isCustom = "OTHER".equals(requestedRole);
        String role = isCustom ? "OTHER" : requestedRole;

        if (isCustom) {
            if (customRole == null || customRole.isBlank()) {
                throw new BusinessException(400, "请输入自定义身份");
            }
        } else if (!REGISTERABLE_ROLES.contains(role)) {
            throw new BusinessException(400, "不支持该角色");
        }
        if (memberRepository.existsByUsername(username)) {
            throw new BusinessException(409, "账号已存在");
        }
        if (memberRepository.existsByName(displayName)) {
            throw new BusinessException(409, "显示姓名已被使用");
        }
        if (memberRepository.existsByPhone(phone)) {
            throw new BusinessException(409, "该手机号已绑定账号");
        }

        smsVerificationService.verifyCode(phone, SmsPurpose.REGISTER, request.smsCode());

        Member member = new Member();
        member.setUsername(username);
        member.setRole(role);
        member.setName(displayName);
        member.setPassword(passwordEncoder.encode(request.password()));
        member.setPhone(phone);
        member.setPhoneVerifiedAt(java.time.LocalDateTime.now());
        member.setCustom(isCustom);
        member.setCustomRoleTitle(isCustom ? customRole : null);

        try {
            Member saved = memberRepository.save(member);
            return ResponseEntity.ok(authTokenService.createLoginResponse(saved));
        } catch (DataIntegrityViolationException exception) {
            throw new BusinessException(409, "账号或显示姓名已存在");
        }
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        String username = normalizeUsername(request.username());
        Member member = memberRepository.findByUsername(username)
                .filter(candidate -> passwordEncoder.matches(request.password(), candidate.getPassword()))
                .orElseThrow(() -> new BusinessException(401, "账号或密码不正确"));
        return ResponseEntity.ok(authTokenService.createLoginResponse(member));
    }

    private String normalizeUsername(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeRole(String role) {
        return role.trim().toUpperCase(Locale.ROOT);
    }
}
