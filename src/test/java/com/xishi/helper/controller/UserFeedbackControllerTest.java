package com.xishi.helper.controller;

import com.xishi.helper.TestMemberFactory;
import com.xishi.helper.dto.UserFeedbackResponse;
import com.xishi.helper.entity.Member;
import com.xishi.helper.repository.MemberRepository;
import com.xishi.helper.security.JwtAuthenticationFilter;
import com.xishi.helper.security.JwtService;
import com.xishi.helper.security.RateLimitService;
import com.xishi.helper.security.SecurityConfig;
import com.xishi.helper.service.UserFeedbackService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserFeedbackController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        UserFeedbackControllerTest.JwtTestConfiguration.class
})
class UserFeedbackControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UserFeedbackService feedbackService;

    @MockitoBean
    private RateLimitService rateLimitService;

    @MockitoBean
    private MemberRepository memberRepository;

    @Test
    void feedbackRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/feedback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rating": 5, "message": "很好用"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedMemberCanSubmitFeedback() throws Exception {
        Member member = TestMemberFactory.member(1L, "groom", "GROOM", "新郎");
        when(memberRepository.findById(1L)).thenReturn(java.util.Optional.of(member));
        when(feedbackService.submit(eq(1L), eq("新郎"), eq("GROOM"), any()))
                .thenReturn(new UserFeedbackResponse(
                        1L,
                        "新郎",
                        "GROOM",
                        "/dashboard/tasks",
                        5,
                        "很好用",
                        LocalDateTime.of(2026, 11, 24, 12, 0)));
        String token = jwtService.generateAccessToken(member);

        mockMvc.perform(post("/api/feedback")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"page": "/dashboard/tasks", "rating": 5, "message": "很好用"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rating").value(5));
    }

    @Test
    void invalidRatingReturnsBadRequest() throws Exception {
        Member member = TestMemberFactory.member(1L, "groom", "GROOM", "新郎");
        when(memberRepository.findById(1L)).thenReturn(java.util.Optional.of(member));
        String token = jwtService.generateAccessToken(member);

        mockMvc.perform(post("/api/feedback")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rating": 8, "message": "评分错误"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("评分必须为 1-5 分"));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class JwtTestConfiguration {
        @Bean
        JwtService jwtService() {
            return new JwtService(
                    "feedback-controller-test-secret-at-least-thirty-two-bytes-2026",
                    60_000,
                    120_000);
        }
    }
}
