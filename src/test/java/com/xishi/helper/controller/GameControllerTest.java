package com.xishi.helper.controller;

import com.xishi.helper.TestMemberFactory;
import com.xishi.helper.entity.Game;
import com.xishi.helper.entity.Member;
import com.xishi.helper.repository.MemberRepository;
import com.xishi.helper.security.JwtAuthenticationFilter;
import com.xishi.helper.security.JwtService;
import com.xishi.helper.security.SecurityConfig;
import com.xishi.helper.service.GameService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GameController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        GameControllerTest.JwtTestConfiguration.class
})
class GameControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private GameService gameService;

    @MockitoBean
    private MemberRepository memberRepository;

    @Test
    void gamesRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/games"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void authenticatedMemberReceivesGameList() throws Exception {
        Member member = TestMemberFactory.member(1L, "groom", "GROOM", "新郎");
        Game game = new Game();
        game.setId(1L);
        game.setName("猜歌名");
        game.setProps("音箱");
        game.setRules("播放前奏并抢答");
        when(memberRepository.findById(1L)).thenReturn(java.util.Optional.of(member));
        when(gameService.getGames()).thenReturn(List.of(game));
        String token = jwtService.generateAccessToken(member);

        mockMvc.perform(get("/api/games")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("猜歌名"))
                .andExpect(jsonPath("$.data[0].rules").value("播放前奏并抢答"));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class JwtTestConfiguration {
        @Bean
        JwtService jwtService() {
            return new JwtService(
                    "game-controller-test-secret-at-least-thirty-two-bytes-2026",
                    60_000,
                    120_000);
        }
    }
}
