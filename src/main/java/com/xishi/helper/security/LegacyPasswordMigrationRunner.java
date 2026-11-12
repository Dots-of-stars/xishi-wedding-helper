package com.xishi.helper.security;

import com.xishi.helper.entity.Member;
import com.xishi.helper.repository.MemberRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.regex.Pattern;

/**
 * 兼容已有成员表中的旧明文密码。已是 BCrypt 的值不会重复编码。
 */
@Component
public class LegacyPasswordMigrationRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(LegacyPasswordMigrationRunner.class);
    private static final Pattern BCRYPT_PATTERN =
            Pattern.compile("^\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}$");

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    public LegacyPasswordMigrationRunner(MemberRepository memberRepository, PasswordEncoder passwordEncoder) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<Member> legacyMembers = memberRepository.findAll().stream()
                .filter(member -> member.getPassword() != null)
                .filter(member -> !BCRYPT_PATTERN.matcher(member.getPassword()).matches())
                .toList();

        if (legacyMembers.isEmpty()) {
            return;
        }

        for (Member member : legacyMembers) {
            member.setPassword(passwordEncoder.encode(member.getPassword()));
            member.setTokenVersion(member.getTokenVersion() + 1);
        }
        memberRepository.saveAll(legacyMembers);
        log.info("Migrated {} legacy plaintext member password(s) to BCrypt", legacyMembers.size());
    }
}
