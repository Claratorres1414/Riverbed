package com.project.riverbed.domain.game;

import com.project.riverbed.domain.game.dtos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Fachada (Facade) das operações de partidas.
 * O controller depende somente desta classe; a lógica de negócio permanece em GameService.
 */
@Component
@RequiredArgsConstructor
public class GameFacade {

    private final GameService gameService;

    public JoinGameResponse createGame(CreateGameRequest request) {
        return gameService.createGame(request);
    }

    public List<AvailableGameResponse> findAvailableGames() {
        return gameService.findAvailableGames();
    }

    public GameDetailResponse getGameDetails(UUID gameId) {
        return gameService.getGameDetails(gameId);
    }

    public JoinGameResponse joinGame(UUID gameId, UUID playerId) {
        return gameService.joinGame(gameId, playerId);
    }

    public List<UUID> findPlayerIds(UUID gameId) {
        return gameService.findPlayerIds(gameId);
    }

    public StartGameResponse startGame(UUID gameId, StartGameRequest request) {
        return gameService.startGame(gameId, request);
    }
}
