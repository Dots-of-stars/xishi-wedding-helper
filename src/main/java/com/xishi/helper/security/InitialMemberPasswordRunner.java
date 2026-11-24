package com.xishi.helper.security;

import com.xishi.helper.entity.Member;
import com.xishi.helper.repository.MemberRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 用部署环境中的密码替换仍在使用的本地演示密码。
 * 只处理仍与演示密码匹配的预置账号，不会覆盖用户后来设置的密码。
 */
@Component
public class InitialMemberPasswordRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(InitialMemberPasswordRunner.class);
    private static final String LOCAL_DEMO_PASSWORD = "888888";
    private static final List<String> PRELOADED_USERNAMES = List.of(
            "groom",
            "bride",
            "sibling",
            "father",
            "mother",
            "host");

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final String initialPassword;

    public InitialMemberPasswordRunner(
            MemberRepository memberRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.security.initial-member-password:}") String initialPassword) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
        this.initialPassword = initialPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (initialPassword == null || initialPassword.isBlank()) {
            return;
        }
        if (initialPassword.length() < 8) {
            throw new IllegalStateException("INITIAL_MEMBER_PASSWORD 至少需要 8 个字符");
        }

        int updated = 0;
        for (String username : PRELOADED_USERNAMES) {
            Member member = memberRepository.findByUsername(username).orElse(null);
            if (member != null && passwordEncoder.matches(LOCAL_DEMO_PASSWORD, member.getPassword())) {
                member.setPassword(passwordEncoder.encode(initialPassword));
                member.setTokenVersion(member.getTokenVersion() + 1);
                memberRepository.save(member);
                updated++;
            }
        }
        if (updated > 0) {
            log.info("Rotated the local demo password for {} preloaded member account(s)", updated);
        }
    }
}
