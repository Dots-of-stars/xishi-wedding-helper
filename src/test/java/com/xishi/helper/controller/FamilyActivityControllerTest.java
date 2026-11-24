package com.xishi.helper.controller;

import com.xishi.helper.TestMemberFactory;
import com.xishi.helper.dto.FamilyActivityResponse;
import com.xishi.helper.entity.Member;
import com.xishi.helper.repository.MemberRepository;
import com.xishi.helper.security.JwtAuthenticationFilter;
import com.xishi.helper.security.JwtService;
import com.xishi.helper.security.SecurityConfig;
import com.xishi.helper.service.FamilyActivityService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FamilyActivityController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        FamilyActivityControllerTest.JwtTestConfiguration.class
})
class FamilyActivityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private FamilyActivityService activityService;

    @MockitoBean
    private MemberRepository memberRepository;

    @Test
    void activityRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/activity"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedMemberReceivesRecentActivity() throws Exception {
        Member member = TestMemberFactory.member(1L, "groom", "GROOM", "新郎");
        FamilyActivityResponse activity = new FamilyActivityResponse(
                8L,
                "新郎",
                "GIFT_RECORDED",
                "登记了一笔宾客礼金（金额已脱敏）",
                LocalDateTime.of(2026, 11, 24, 12, 0));
        when(memberRepository.findById(1L)).thenReturn(java.util.Optional.of(member));
        when(activityService.getRecent(20)).thenReturn(List.of(activity));
        String token = jwtService.generateAccessToken(member);

        mockMvc.perform(get("/api/activity")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].actorName").value("新郎"))
                .andExpect(jsonPath("$.data[0].summary").value("登记了一笔宾客礼金（金额已脱敏）"));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class JwtTestConfiguration {
        @Bean
        JwtService jwtService() {
            return new JwtService(
                    "activity-controller-test-secret-at-least-thirty-two-bytes-2026",
                    60_000,
                    120_000);
        }
    }
}
