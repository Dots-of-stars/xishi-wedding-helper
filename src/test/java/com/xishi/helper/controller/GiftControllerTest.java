package com.xishi.helper.controller;

import com.xishi.helper.TestMemberFactory;
import com.xishi.helper.entity.Member;
import com.xishi.helper.repository.MemberRepository;
import com.xishi.helper.security.JwtAuthenticationFilter;
import com.xishi.helper.security.JwtService;
import com.xishi.helper.security.SecurityConfig;
import com.xishi.helper.service.GiftService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GiftController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        GiftControllerTest.JwtTestConfiguration.class
})
class GiftControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private GiftService giftService;

    @MockitoBean
    private MemberRepository memberRepository;

    @Test
    void groomRoleCannotReadGiftLedger() throws Exception {
        when(giftService.isParentRole("GROOM")).thenReturn(false);
        Member groom = TestMemberFactory.member(2L, "groom", "GROOM", "新郎");
        when(memberRepository.findById(2L)).thenReturn(java.util.Optional.of(groom));
        String token = jwtService.generateAccessToken(groom);

        mockMvc.perform(get("/api/gifts")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("无权限访问礼金账本"));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class JwtTestConfiguration {
        @Bean
        JwtService jwtService() {
            return new JwtService(
                    "controller-test-secret-with-at-least-thirty-two-bytes-2026",
                    60_000,
                    120_000);
        }
    }
}
