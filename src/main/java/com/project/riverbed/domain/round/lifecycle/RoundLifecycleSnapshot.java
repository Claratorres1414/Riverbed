package com.project.riverbed.domain.round.lifecycle;

import com.project.riverbed.domain.card.entitys.Card;

import java.util.List;
import java.util.UUID;


public record RoundLifecycleSnapshot(
        UUID roundId,
        RoundPhase phase,
        List<Card> communityCards,
        List<UUID> activePlayers,
        List<UUID> foldedPlayers,
        List<UUID> pendingPlayers,
        boolean awaitingWinnerVerification,
        boolean decidedByFold
) {
}
