package com.project.riverbed.domain.betting;

import com.project.riverbed.domain.pot.Pot;
import com.project.riverbed.domain.wallet.TableWallets;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Fachada para centralizar as operações de gerenciamento dos ciclos de apostas por rodada.
 */
@Component
@RequiredArgsConstructor
public class BettingFacade {

    private final BettingService bettingService;

    public BettingStageResult startRoundBetting(
            UUID roundId,
            List<UUID> playerOrder,
            UUID startingPlayerId,
            TableWallets wallets,
            Pot pot
    ) {
        return bettingService.startRoundBetting(roundId, playerOrder, startingPlayerId, wallets, pot);
    }

    public BettingActionRecord executeAction(
            UUID roundId,
            UUID playerId,
            BettingActionType actionType,
            long amount
    ) {
        return bettingService.executeAction(roundId, playerId, actionType, amount);
    }

    public BettingStageResult advanceToNextStage(UUID roundId) {
        return bettingService.advanceToNextStage(roundId);
    }

    public BettingStageResult getCurrentStageResult(UUID roundId) {
        return bettingService.getCurrentStageResult(roundId);
    }

    public UUID getActivePlayerId(UUID roundId) {
        return bettingService.getActivePlayerId(roundId);
    }

    public boolean isRoundBettingFinished(UUID roundId) {
        return bettingService.isRoundBettingFinished(roundId);
    }

    public void removeRound(UUID roundId) {
        bettingService.removeRound(roundId);
    }
}
