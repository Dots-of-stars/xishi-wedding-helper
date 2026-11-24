package com.xishi.helper.service;

import com.xishi.helper.entity.Game;
import com.xishi.helper.repository.GameRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GameServiceTest {

    @Mock
    private GameRepository gameRepository;

    @InjectMocks
    private GameService gameService;

    @Test
    void getGamesReturnsRepositoryResultsInIdOrder() {
        Game game = new Game();
        game.setId(1L);
        game.setName("猜歌名");
        when(gameRepository.findAll(any(Sort.class))).thenReturn(List.of(game));

        List<Game> result = gameService.getGames();

        assertEquals(1, result.size());
        assertEquals("猜歌名", result.get(0).getName());
        verify(gameRepository).findAll(Sort.by(Sort.Direction.ASC, "id"));
    }
}
