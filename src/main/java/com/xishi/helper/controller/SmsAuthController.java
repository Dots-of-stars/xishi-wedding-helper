package com.xishi.helper.controller;

import com.xishi.helper.dto.BindPhoneRequest;
import com.xishi.helper.dto.LoginResponse;
import com.xishi.helper.dto.SendSmsCodeRequest;
import com.xishi.helper.dto.SendSmsCodeResponse;
import com.xishi.helper.dto.SmsLoginRequest;
import com.xishi.helper.entity.Member;
import com.xishi.helper.exception.BusinessException;
import com.xishi.helper.repository.MemberRepository;
import com.xishi.helper.security.AuthTokenService;
import com.xishi.helper.security.AuthenticatedMember;
import com.xishi.helper.security.SecurityUtils;
import com.xishi.helper.sms.SmsPurpose;
import com.xishi.helper.sms.SmsVerificationService;
import jakarta.validation.Valid;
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

    public SmsAuthController(
            MemberRepository memberRepository,
            SmsVerificationService smsVerificationService,
            AuthTokenService authTokenService) {
        this.memberRepository = memberRepository;
        this.smsVerificationService = smsVerificationService;
        this.authTokenService = authTokenService;
    }

    @PostMapping("/sms/send-code")
    public ResponseEntity<SendSmsCodeResponse> sendCode(@Valid @RequestBody SendSmsCodeRequest request) {
        SmsPurpose purpose = SmsPurpose.from(request.purpose());
        if (purpose == SmsPurpose.BIND) {
            throw new BusinessException(400, "请从已登录账号发起手机号绑定");
        }

        String phone = SmsVerificationService.normalizePhone(request.phone());
        if (purpose == SmsPurpose.REGISTER && memberRepository.existsByPhone(phone)) {
            throw new BusinessException(409, "该手机号已绑定账号");
        }
        if (purpose == SmsPurpose.LOGIN && memberRepository.findByPhone(phone).isEmpty()) {
            throw new BusinessException(404, "该手机号尚未绑定账号");
        }

        return ResponseEntity.ok(smsVerificationService.sendCode(phone, purpose));
    }

    @PostMapping("/sms-login")
    public ResponseEntity<LoginResponse> smsLogin(@Valid @RequestBody SmsLoginRequest request) {
        String phone = SmsVerificationService.normalizePhone(request.phone());
        Member member = memberRepository.findByPhone(phone)
                .orElseThrow(() -> new BusinessException(404, "该手机号尚未绑定账号"));

        smsVerificationService.verifyCode(phone, SmsPurpose.LOGIN, request.code());
        return ResponseEntity.ok(authTokenService.createLoginResponse(member));
    }

    @PostMapping("/sms/bind-code")
    public ResponseEntity<SendSmsCodeResponse> sendBindCode(
            @Valid @RequestBody SendSmsCodeRequest request) {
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
