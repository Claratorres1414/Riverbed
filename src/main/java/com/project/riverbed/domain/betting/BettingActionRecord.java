package com.project.riverbed.domain.betting;

import java.util.UUID;

/**
 * Registro imutável de uma ação realizada por um jogador durante uma etapa de apostas (RF06).
 */
public record BettingActionRecord(
        int sequence,
        UUID playerId,
        BettingStage stage,
        BettingActionType actionType,
        long amountPaid,
        long totalBetInStage,
        long potTotalAfterAction
) {
}
