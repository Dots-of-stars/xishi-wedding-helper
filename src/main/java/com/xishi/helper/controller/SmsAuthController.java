package com.xishi.helper.controller;

import com.xishi.helper.dto.AuthSessionResult;
import com.xishi.helper.dto.BindPhoneRequest;
import com.xishi.helper.dto.LoginResponse;
import com.xishi.helper.dto.SendSmsCodeRequest;
import com.xishi.helper.dto.SendSmsCodeResponse;
import com.xishi.helper.dto.SmsLoginRequest;
import com.xishi.helper.entity.Member;
import com.xishi.helper.exception.BusinessException;
import com.xishi.helper.repository.MemberRepository;
import com.xishi.helper.security.AuthTokenService;
import com.xishi.helper.security.AuthCookieService;
import com.xishi.helper.security.AuthenticatedMember;
import com.xishi.helper.security.ClientIpResolver;
import com.xishi.helper.security.RateLimitService;
import com.xishi.helper.security.SecurityUtils;
import com.xishi.helper.sms.SmsPurpose;
import com.xishi.helper.sms.SmsVerificationService;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class SmsAuthController {

    private final MemberRepository memberRepository;
    private final SmsVerificationService smsVerificationService;
    private final AuthTokenService authTokenService;
    private final RateLimitService rateLimitService;
    private final ClientIpResolver clientIpResolver;
    private final AuthCookieService authCookieService;

    public SmsAuthController(
            MemberRepository memberRepository,
            SmsVerificationService smsVerificationService,
            AuthTokenService authTokenService,
            RateLimitService rateLimitService,
            ClientIpResolver clientIpResolver,
            AuthCookieService authCookieService) {
        this.memberRepository = memberRepository;
        this.smsVerificationService = smsVerificationService;
        this.authTokenService = authTokenService;
        this.rateLimitService = rateLimitService;
        this.clientIpResolver = clientIpResolver;
        this.authCookieService = authCookieService;
    }

    @PostMapping("/sms/send-code")
    public ResponseEntity<SendSmsCodeResponse> sendCode(
            @Valid @RequestBody SendSmsCodeRequest request,
            HttpServletRequest httpRequest) {
        SmsPurpose purpose = SmsPurpose.from(request.purpose());
        if (purpose == SmsPurpose.BIND) {
            throw new BusinessException(400, "请从已登录账号发起手机号绑定");
        }

        String phone = SmsVerificationService.normalizePhone(request.phone());
        rateLimitService.checkSmsCode(clientIpResolver.resolve(httpRequest), phone);
        boolean accountExists = memberRepository.findByPhone(phone).isPresent();
        if (purpose == SmsPurpose.REGISTER && accountExists) {
            return ResponseEntity.ok(smsVerificationService.suppressedResponse());
        }
        if (purpose == SmsPurpose.LOGIN && !accountExists) {
            return ResponseEntity.ok(smsVerificationService.suppressedResponse());
        }

        return ResponseEntity.ok(smsVerificationService.sendCode(phone, purpose));
    }

    @PostMapping("/sms-login")
    public ResponseEntity<LoginResponse> smsLogin(
            @Valid @RequestBody SmsLoginRequest request,
            HttpServletRequest httpRequest) {
        String phone = SmsVerificationService.normalizePhone(request.phone());
        rateLimitService.checkSmsLogin(clientIpResolver.resolve(httpRequest), phone);
        Member member = memberRepository.findByPhone(phone)
                .orElseThrow(() -> new BusinessException(401, "手机号或验证码不正确"));

        smsVerificationService.verifyCode(phone, SmsPurpose.LOGIN, request.code());
        AuthSessionResult session = authTokenService.createSession(member);
        return authCookieService.withRefreshCookie(ResponseEntity.ok(), session);
    }

    @PostMapping("/sms/bind-code")
    public ResponseEntity<SendSmsCodeResponse> sendBindCode(
            @Valid @RequestBody SendSmsCodeRequest request,
            HttpServletRequest httpRequest) {
        AuthenticatedMember current = SecurityUtils.requireCurrentMember();
        Member member = memberRepository.findById(current.memberId())
                .orElseThrow(() -> new BusinessException(401, "账号不存在"));
        if (member.getPhone() != null && !member.getPhone().isBlank()) {
            throw new BusinessException(409, "当前账号已绑定手机号");
        }

        String phone = SmsVerificationService.normalizePhone(request.phone());
        rateLimitService.checkSmsCode(clientIpResolver.resolve(httpRequest), phone);
        if (memberRepository.existsByPhone(phone)) {
            throw new BusinessException(409, "该手机号已绑定其他账号");
        }

        return ResponseEntity.ok(smsVerificationService.sendCode(phone, SmsPurpose.BIND));
    }

    @PostMapping("/bind-phone")
    @Transactional
    public ResponseEntity<Map<String, String>> bindPhone(@Valid @RequestBody BindPhoneRequest request) {
        AuthenticatedMember current = SecurityUtils.requireCurrentMember();
        Member member = memberRepository.findById(current.memberId())
                .orElseThrow(() -> new BusinessException(401, "账号不存在"));
        if (member.getPhone() != null && !member.getPhone().isBlank()) {
            throw new BusinessException(409, "当前账号已绑定手机号");
        }

        String phone = SmsVerificationService.normalizePhone(request.phone());
        if (memberRepository.existsByPhone(phone)) {
            throw new BusinessException(409, "该手机号已绑定其他账号");
        }

        smsVerificationService.verifyCode(phone, SmsPurpose.BIND, request.code());
        member.setPhone(phone);
        member.setPhoneVerifiedAt(LocalDateTime.now());
        memberRepository.save(member);
        return ResponseEntity.ok(Map.of(
                "message", "手机号绑定成功",
                "phone", phone));
    }
}
