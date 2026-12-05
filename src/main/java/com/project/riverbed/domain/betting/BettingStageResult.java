package com.project.riverbed.domain.betting;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Resultado consolidado de uma etapa de apostas para o gerenciamento do ciclo de vida da rodada (RF17).
 */
public record BettingStageResult(
        UUID roundId,
        BettingStage stage,
        BettingStageStatus status,
        long highestBet,
        long potTotal,
        List<UUID> remainingPlayers,
        List<UUID> activePlayers,
        List<UUID> foldedPlayers,
        List<UUID> allInPlayers,
        boolean roundDecidedByFold,
        boolean canContinueBettingInNextStages,
        Map<UUID, Long> stageBets,
        List<BettingActionRecord> actions
) {
}
