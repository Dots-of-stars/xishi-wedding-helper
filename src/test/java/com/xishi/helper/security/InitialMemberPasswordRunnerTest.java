package com.xishi.helper.security;

import com.xishi.helper.TestMemberFactory;
import com.xishi.helper.entity.Member;
import com.xishi.helper.repository.MemberRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InitialMemberPasswordRunnerTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Test
    void rotatesPasswordForAllPreloadedAccountsOnlyWhenDemoPasswordIsStillUsed() {
        List<String> usernames = List.of(
                "groom",
                "bride",
                "sibling",
                "father",
                "mother",
                "host");

        long id = 1L;
        for (String username : usernames) {
            Member member = TestMemberFactory.member(id++, username, "ROLE", username);
            member.setPassword("demo-hash");
            when(memberRepository.findByUsername(username)).thenReturn(Optional.of(member));
        }
        when(passwordEncoder.matches("888888", "demo-hash")).thenReturn(true);
        when(passwordEncoder.encode("new-password")).thenReturn("encoded-new-password");

        InitialMemberPasswordRunner runner = new InitialMemberPasswordRunner(
                memberRepository,
                passwordEncoder,
                "new-password");

        runner.run(null);

        verify(memberRepository, times(6)).save(org.mockito.ArgumentMatchers.any(Member.class));
        verify(passwordEncoder, times(6)).encode("new-password");
        verify(passwordEncoder, times(6)).matches("888888", "demo-hash");
    }
}
