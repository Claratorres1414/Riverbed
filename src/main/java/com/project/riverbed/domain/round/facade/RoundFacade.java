package com.project.riverbed.domain.round.facade;

import com.project.riverbed.domain.round.dtos.PrivateCardsResponse;
import com.project.riverbed.domain.round.dtos.RoundStartResponse;
import com.project.riverbed.domain.round.dtos.TableCardsResponse;
import com.project.riverbed.domain.round.dtos.WinnerResponse;
import com.project.riverbed.domain.round.lifecycle.RoundLifecycleSnapshot;
import com.project.riverbed.domain.round.services.RoundService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class RoundFacade {
    private final RoundService roundService;

    public RoundStartResponse startRound(UUID gameId) {
        return roundService.startRound(gameId);
    }

    public PrivateCardsResponse getPrivateCards(UUID roundId, UUID playerId) {
        return roundService.getPrivateCards(roundId, playerId);
    }

    public TableCardsResponse getAllTableCards(UUID roundId) {
        return roundService.getAllTableCards(roundId);
    }

    public RoundLifecycleSnapshot getLifecycle(UUID roundId) {
        return roundService.getLifecycle(roundId);
    }

    public RoundLifecycleSnapshot completePlayerAction(UUID roundId, UUID playerId) {
        return roundService.completePlayerAction(roundId, playerId);
    }

    public RoundLifecycleSnapshot foldPlayer(UUID roundId, UUID playerId) {
        return roundService.foldPlayer(roundId, playerId);
    }

    public WinnerResponse endRound(UUID roundId) {
        return roundService.endRound(roundId);
    }

    public void truncate(UUID roundId) {
        roundService.truncate(roundId);
    }
}
