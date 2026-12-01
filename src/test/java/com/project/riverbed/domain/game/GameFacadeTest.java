package com.project.riverbed.domain.game;

import com.project.riverbed.domain.game.dtos.GameDetailResponse;
import com.project.riverbed.domain.game.dtos.JoinGameResponse;
import com.project.riverbed.domain.game.dtos.StartGameResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameFacadeTest {

    @Mock
    private GameService gameService;

    @InjectMocks
    private GameFacade gameFacade;

    @Test
    void shouldDelegateGameCreationToService() {
        JoinGameResponse expected = new JoinGameResponse(UUID.randomUUID(), UUID.randomUUID());
        when(gameService.createGame(null)).thenReturn(expected);

        assertSame(expected, gameFacade.createGame(null));
        verify(gameService).createGame(null);
    }

    @Test
    void shouldDelegateAvailableGamesQuery() {
        when(gameService.findAvailableGames()).thenReturn(List.of());

        assertTrue(gameFacade.findAvailableGames().isEmpty());
        verify(gameService).findAvailableGames();
    }

    @Test
    void shouldDelegateGameDetailsQuery() {
        UUID gameId = UUID.randomUUID();
        GameDetailResponse expected = new GameDetailResponse(
                gameId, GameStatus.AGUARDANDO_JOGADORES, 4, UUID.randomUUID()
        );
        when(gameService.getGameDetails(gameId)).thenReturn(expected);

        assertSame(expected, gameFacade.getGameDetails(gameId));
        verify(gameService).getGameDetails(gameId);
    }

    @Test
    void shouldDelegateJoinGame() {
        UUID gameId = UUID.randomUUID();
        UUID playerId = UUID.randomUUID();
        JoinGameResponse expected = new JoinGameResponse(gameId, playerId);
        when(gameService.joinGame(gameId, playerId)).thenReturn(expected);

        assertSame(expected, gameFacade.joinGame(gameId, playerId));
        verify(gameService).joinGame(gameId, playerId);
    }

    @Test
    void shouldDelegatePlayerListQuery() {
        UUID gameId = UUID.randomUUID();
        List<UUID> players = List.of(UUID.randomUUID(), UUID.randomUUID());
        when(gameService.findPlayerIds(gameId)).thenReturn(players);

        assertEquals(players, gameFacade.findPlayerIds(gameId));
        verify(gameService).findPlayerIds(gameId);
    }

    @Test
    void shouldDelegateStartGame() {
        UUID gameId = UUID.randomUUID();
        StartGameResponse expected = new StartGameResponse(gameId, GameStatus.EM_ANDAMENTO);
        when(gameService.startGame(gameId, null)).thenReturn(expected);

        assertSame(expected, gameFacade.startGame(gameId, null));
        verify(gameService).startGame(gameId, null);
    }
}
