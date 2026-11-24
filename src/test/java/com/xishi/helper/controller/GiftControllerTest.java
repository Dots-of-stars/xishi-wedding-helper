package com.xishi.helper.controller;

import com.xishi.helper.TestMemberFactory;
import com.xishi.helper.dto.GiftLedgerResponse;
import com.xishi.helper.entity.Member;
import com.xishi.helper.entity.GiftRecord;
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

import java.math.BigDecimal;
import java.util.List;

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

    @Test
    void parentReceivesServerCalculatedGiftSummary() throws Exception {
        GiftRecord record = new GiftRecord();
        record.setId(1L);
        record.setGuestName("李阿姨");
        record.setAmount(new BigDecimal("1200.00"));
        record.setRelation("邻居");
        GiftLedgerResponse ledger = new GiftLedgerResponse(
                List.of(record),
                new BigDecimal("1200.00"),
                1);
        when(giftService.isParentRole("FATHER")).thenReturn(true);
        when(giftService.getGiftLedger("FATHER")).thenReturn(ledger);
        Member father = TestMemberFactory.member(3L, "father", "FATHER", "爸爸");
        when(memberRepository.findById(3L)).thenReturn(java.util.Optional.of(father));
        String token = jwtService.generateAccessToken(father);

        mockMvc.perform(get("/api/gifts")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].guestName").value("李阿姨"))
                .andExpect(jsonPath("$.data.total").value(1200.00))
                .andExpect(jsonPath("$.data.count").value(1));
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
