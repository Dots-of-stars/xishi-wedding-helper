package com.xishi.helper.sms;

import com.xishi.helper.dto.SendSmsCodeResponse;
import com.xishi.helper.entity.SmsVerificationCode;
import com.xishi.helper.repository.SmsVerificationCodeRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
public class SmsVerificationService {

    private static final String SEND_CONFIRMATION =
            "如果该手机号符合当前用途，验证码将发送";

    private final SmsVerificationCodeRepository codeRepository;
    private final SmsCodeSender smsCodeSender;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();
    private final long expirationSeconds;
    private final long resendSeconds;
    private final int maxAttempts;
    private final boolean exposeDebugCode;

    public SmsVerificationService(
            SmsVerificationCodeRepository codeRepository,
            SmsCodeSender smsCodeSender,
            PasswordEncoder passwordEncoder,
            @Value("${app.sms.code-expiration-seconds:300}") long expirationSeconds,
            @Value("${app.sms.resend-seconds:60}") long resendSeconds,
            @Value("${app.sms.max-attempts:5}") int maxAttempts,
            @Value("${app.sms.expose-debug-code:false}") boolean exposeDebugCode) {
        this.codeRepository = codeRepository;
        this.smsCodeSender = smsCodeSender;
        this.passwordEncoder = passwordEncoder;
        this.expirationSeconds = expirationSeconds;
        this.resendSeconds = resendSeconds;
        this.maxAttempts = maxAttempts;
        this.exposeDebugCode = exposeDebugCode;
    }

    @Transactional
    public SendSmsCodeResponse sendCode(String phone, SmsPurpose purpose) {
        SmsVerificationCode latest = codeRepository
                .findTopByPhoneAndPurposeOrderByCreatedAtDesc(phone, purpose.name())
                .orElse(null);
        if (latest != null && latest.getCreatedAt().plusSeconds(resendSeconds).isAfter(LocalDateTime.now())) {
            throw new SmsCodeException(HttpStatus.TOO_MANY_REQUESTS, "请稍后再获取验证码");
        }

        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        SmsVerificationCode verification = new SmsVerificationCode();
        verification.setPhone(phone);
        verification.setPurpose(purpose.name());
        verification.setCodeHash(passwordEncoder.encode(code));
        verification.setCreatedAt(LocalDateTime.now());
        verification.setExpiresAt(LocalDateTime.now().plusSeconds(expirationSeconds));
        verification.setAttempts(0);
        verification.setConsumed(false);
        SmsVerificationCode saved = codeRepository.save(verification);

        try {
            smsCodeSender.send(phone, code, purpose);
        } catch (RuntimeException exception) {
            codeRepository.delete(saved);
            throw new SmsCodeException(HttpStatus.BAD_GATEWAY, "验证码发送失败，请稍后重试");
        }

        return new SendSmsCodeResponse(
                SEND_CONFIRMATION,
                expirationSeconds,
                resendSeconds,
                exposeDebugCode ? code : null);
    }

    public SendSmsCodeResponse suppressedResponse() {
        return new SendSmsCodeResponse(
                SEND_CONFIRMATION,
                expirationSeconds,
                resendSeconds,
                null);
    }

    @Transactional
    public void verifyCode(String phone, SmsPurpose purpose, String code) {
        SmsVerificationCode verification = codeRepository
                .findTopByPhoneAndPurposeAndConsumedFalseOrderByCreatedAtDesc(phone, purpose.name())
                .orElseThrow(() -> new SmsCodeException(HttpStatus.BAD_REQUEST, "验证码不存在或已使用"));

        if (verification.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new SmsCodeException(HttpStatus.BAD_REQUEST, "验证码已过期");
        }
        if (verification.getAttempts() >= maxAttempts) {
            throw new SmsCodeException(HttpStatus.TOO_MANY_REQUESTS, "验证码尝试次数过多，请重新获取");
        }
        if (!passwordEncoder.matches(code, verification.getCodeHash())) {
            verification.setAttempts(verification.getAttempts() + 1);
            codeRepository.save(verification);
            throw new SmsCodeException(HttpStatus.BAD_REQUEST, "验证码错误");
        }

        verification.setConsumed(true);
        codeRepository.save(verification);
    }

    public static String normalizePhone(String phone) {
        return phone == null ? null : phone.trim();
    }
}
