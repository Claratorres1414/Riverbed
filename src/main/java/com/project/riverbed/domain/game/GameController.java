package com.project.riverbed.domain.game;

import com.project.riverbed.domain.game.dtos.*;
import com.project.riverbed.shared.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Depende exclusivamente de GameFacade: nenhum acesso direto a serviços ou repositórios.
 */
@RestController
@RequestMapping("/poker")
@RequiredArgsConstructor
public class GameController {

    private final GameFacade gameFacade;

    @PostMapping("/create-game")
    public ResponseEntity<ApiResponse<JoinGameResponse>> createGame(@RequestBody CreateGameRequest createGameRequest) {
        return ResponseEntity.ok(
                ApiResponse.success(gameFacade.createGame(createGameRequest), "Mesa criada com sucesso")
        );
    }

    @GetMapping("/open-games")
    public List<AvailableGameResponse> findAvailableGames() {
        return gameFacade.findAvailableGames();
    }

    @GetMapping("/{gameId}")
    public ResponseEntity<ApiResponse<GameDetailResponse>> getGameDetails(@PathVariable UUID gameId) {
        return ResponseEntity.ok(
                ApiResponse.success(gameFacade.getGameDetails(gameId), "Partida consultada com sucesso!")
        );
    }

    @GetMapping("/{gameId}/players")
    public ResponseEntity<ApiResponse<List<UUID>>> findPlayerIds(@PathVariable UUID gameId) {
        return ResponseEntity.ok(
                ApiResponse.success(gameFacade.findPlayerIds(gameId), "Jogadores consultados com sucesso!")
        );
    }

    @PostMapping("/{gameId}/join")
    public ResponseEntity<ApiResponse<JoinGameResponse>> joinGame(
            @PathVariable UUID gameId,
            @RequestBody JoinGameRequest request
    ) {
        JoinGameResponse response = gameFacade.joinGame(gameId, request.playerId());

        return ResponseEntity.ok(
                ApiResponse.success(response, "Jogador adicionado à partida com sucesso!")
        );
    }

    @PostMapping("/{gameId}/start")
    public ResponseEntity<ApiResponse<StartGameResponse>> startGame(
            @PathVariable UUID gameId,
            @RequestBody StartGameRequest request
    ) {
        StartGameResponse response = gameFacade.startGame(gameId, request);

        return ResponseEntity.ok(
                ApiResponse.success(response, "Partida iniciada com sucesso!")
        );
    }
}
