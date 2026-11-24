package com.xishi.helper.controller;

import com.xishi.helper.TestMemberFactory;
import com.xishi.helper.entity.Member;
import com.xishi.helper.repository.MemberRepository;
import com.xishi.helper.security.AuthTokenService;
import com.xishi.helper.security.AuthCookieService;
import com.xishi.helper.security.ClientIpResolver;
import com.xishi.helper.security.JwtAuthenticationFilter;
import com.xishi.helper.security.JwtService;
import com.xishi.helper.security.RateLimitService;
import com.xishi.helper.security.SecurityConfig;
import com.xishi.helper.sms.SmsVerificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.when;

@WebMvcTest(AuthController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        AuthControllerTest.JwtTestConfiguration.class
})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private MemberRepository memberRepository;

    @MockitoBean
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private AuthTokenService authTokenService;

    @MockitoBean
    private SmsVerificationService smsVerificationService;

    @MockitoBean
    private RateLimitService rateLimitService;

    @MockitoBean
    private ClientIpResolver clientIpResolver;

    @MockitoBean
    private AuthCookieService authCookieService;

    @Test
    void publicRegistrationCannotCreatePrivilegedFatherAccount() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "attacker",
                                  "displayName": "假爸爸",
                                  "role": "FATHER",
                                  "phone": "13800138000",
                                  "smsCode": "123456",
                                  "password": "12345678"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("该身份为系统预置账号，请直接登录"));
    }

    @Test
    void sessionReturnsMemberIdAndAccessTokenExpiration() throws Exception {
        Member father = TestMemberFactory.member(3L, "father", "FATHER", "爸爸");
        when(memberRepository.findById(3L)).thenReturn(java.util.Optional.of(father));
        String token = jwtService.generateAccessToken(father);

        mockMvc.perform(get("/api/auth/session")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.memberId").value(3))
                .andExpect(jsonPath("$.data.role").value("FATHER"))
                .andExpect(jsonPath("$.data.accessTokenExpiresAt").isNotEmpty());
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class JwtTestConfiguration {
        @Bean
        JwtService jwtService() {
            return new JwtService(
                    "auth-controller-test-secret-at-least-thirty-two-bytes-2026",
                    60_000,
                    120_000);
        }
    }
}
