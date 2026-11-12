package com.xishi.helper.controller;

import com.xishi.helper.repository.MemberRepository;
import com.xishi.helper.security.JwtAuthenticationFilter;
import com.xishi.helper.security.JwtService;
import com.xishi.helper.security.ClientIpResolver;
import com.xishi.helper.security.RateLimitService;
import com.xishi.helper.security.SecurityConfig;
import com.xishi.helper.service.AiService;
import com.xishi.helper.service.SseStreamService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import reactor.core.publisher.Flux;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AiController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        SseStreamService.class,
        PublicAiControllerTest.JwtTestConfiguration.class
})
class PublicAiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AiService aiService;

    @MockitoBean
    private RateLimitService rateLimitService;

    @MockitoBean
    private ClientIpResolver clientIpResolver;

    @MockitoBean
    private MemberRepository memberRepository;

    @Test
    void publicChatAllowsAnonymousSseRequest() throws Exception {
        when(aiService.publicChat("hello")).thenReturn(Flux.just("welcome"));

        MvcResult result = mockMvc.perform(post("/api/ai/public-chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.TEXT_EVENT_STREAM)
                        .content("{\"message\":\"hello\"}"))
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(result))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data:welcome")));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class JwtTestConfiguration {
        @Bean
        JwtService jwtService() {
            return new JwtService(
                    "public-ai-test-secret-with-at-least-thirty-two-bytes-2026",
                    60_000,
                    120_000);
        }
    }
}
