package com.project.riverbed.domain.round.controllers;

import com.project.riverbed.domain.round.dtos.*;
import com.project.riverbed.domain.round.facade.RoundFacade;
import com.project.riverbed.domain.round.lifecycle.RoundLifecycleSnapshot;
import com.project.riverbed.shared.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/poker/rounds")
@RequiredArgsConstructor
public class RoundController {

    private final RoundFacade roundFacade;

    @PostMapping("/{gameId}/start")
    public ResponseEntity<ApiResponse<RoundStartResponse>> startRound(
            @PathVariable UUID gameId
    ) {
        RoundStartResponse response = roundFacade.startRound(gameId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        response,
                        "Rodada iniciada com sucesso!"
                )
        );
    }

    @GetMapping("/{roundId}/players/{playerId}/cards")
    public ResponseEntity<ApiResponse<PrivateCardsResponse>> getPrivateCards(
            @PathVariable UUID roundId,
            @PathVariable UUID playerId
    ) {
        PrivateCardsResponse response =
                roundFacade.getPrivateCards(roundId, playerId);
        return ResponseEntity.ok(
                ApiResponse.success(response, "Cartas privadas consultadas com sucesso!")
        );
    }

    @GetMapping("/{roundId}/lifecycle")
    public ResponseEntity<ApiResponse<RoundLifecycleSnapshot>> getLifecycle(
            @PathVariable UUID roundId
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                roundFacade.getLifecycle(roundId), "Estado da rodada consultado com sucesso!"
        ));
    }

    @PostMapping("/{roundId}/players/{playerId}/acted")
    public ResponseEntity<ApiResponse<RoundLifecycleSnapshot>> completePlayerAction(
            @PathVariable UUID roundId,
            @PathVariable UUID playerId
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                roundFacade.completePlayerAction(roundId, playerId), "Ação do jogador registrada com sucesso!"
        ));
    }

    @PostMapping("/{roundId}/players/{playerId}/fold")
    public ResponseEntity<ApiResponse<RoundLifecycleSnapshot>> foldPlayer(
            @PathVariable UUID roundId,
            @PathVariable UUID playerId
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                roundFacade.foldPlayer(roundId, playerId), "Fold registrado com sucesso!"
        ));
    }

    @GetMapping("/{roundId}/check/community-cards")
    public ResponseEntity<ApiResponse<TableCardsResponse>> checkAllCommunityCards(
            @PathVariable UUID roundId
    ) {
        TableCardsResponse response = roundFacade.getAllTableCards(roundId);
        return ResponseEntity.ok(
                ApiResponse.success(response, "Cartas da mesa buscadas com sucesso!")
        );
    }

    @PostMapping("/{roundId}/end")
    public ResponseEntity<ApiResponse<WinnerResponse>> endRound(
            @PathVariable UUID roundId
    ) {
        WinnerResponse response = roundFacade.endRound(roundId);

        return ResponseEntity.ok(
                ApiResponse.success(response, "Rodada encerrada com sucesso!")
        );
    }

    @PostMapping("/{roundId}/truncate")
    public ResponseEntity<ApiResponse<Void>> truncateRound(
            @PathVariable UUID roundId
    ) {
        roundFacade.truncate(roundId);

        return ResponseEntity.ok(
                ApiResponse.success(null, "Rodada encerrada com sucesso!")
        );
    }
}
