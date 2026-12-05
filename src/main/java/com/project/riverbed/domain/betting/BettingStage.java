package com.project.riverbed.domain.betting;

import java.util.Optional;

/**
 * As quatro etapas de apostas do Texas Hold'em.
 */
public enum BettingStage {
    PRE_FLOP,
    FLOP,
    TURN,
    RIVER;

    /**
     * Retorna a próxima etapa de apostas da rodada, ou vazio após o RIVER.
     */
    public Optional<BettingStage> next() {
        return switch (this) {
            case PRE_FLOP -> Optional.of(FLOP);
            case FLOP -> Optional.of(TURN);
            case TURN -> Optional.of(RIVER);
            case RIVER -> Optional.empty();
        };
    }
}
