package com.project.riverbed.domain.round.lifecycle;

import com.project.riverbed.domain.round.lifecycle.exceptions.InvalidRoundStateException;
import com.project.riverbed.domain.round.lifecycle.exceptions.RoundLifecycleNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


@Service
@RequiredArgsConstructor
public class RoundLifecycleService {

    private final CommunityCardDealer communityCardDealer;
    private final StageCompletionPolicy stageCompletionPolicy;

    private final Map<UUID, RoundLifecycle> lifecycles = new ConcurrentHashMap<>();

    public RoundLifecycleSnapshot start(UUID roundId, List<UUID> playerIds) {
        RoundLifecycle lifecycle = new RoundLifecycle(
                roundId, playerIds, communityCardDealer, stageCompletionPolicy
        );

        if (lifecycles.putIfAbsent(roundId, lifecycle) != null) {
            throw new InvalidRoundStateException(
                    "O ciclo de vida da rodada " + roundId + " já foi iniciado."
            );
        }
        return lifecycle.snapshot();
    }

    public RoundLifecycleSnapshot playerActed(UUID roundId, UUID playerId) {
        RoundLifecycle lifecycle = require(roundId);
        lifecycle.playerActed(playerId);
        return lifecycle.snapshot();
    }

    public RoundLifecycleSnapshot playerFolded(UUID roundId, UUID playerId) {
        RoundLifecycle lifecycle = require(roundId);
        lifecycle.playerFolded(playerId);
        return lifecycle.snapshot();
    }

    /** Sincroniza Fold registrado pelo BettingService, sem usar a política antiga de ações. */
    public RoundLifecycleSnapshot recordBettingFold(UUID roundId, UUID playerId) {
        RoundLifecycle lifecycle = require(roundId);
        lifecycle.recordBettingFold(playerId);
        return lifecycle.snapshot();
    }

    /** Avança o board após o encerramento confirmado de uma etapa de apostas. */
    public RoundLifecycleSnapshot advanceAfterBettingStage(UUID roundId) {
        RoundLifecycle lifecycle = require(roundId);
        lifecycle.advanceAfterBettingStage();
        return lifecycle.snapshot();
    }

    /** Distribui automaticamente as cartas restantes até o Showdown quando as apostas cessam. */
    public RoundLifecycleSnapshot runOutBoard(UUID roundId) {
        RoundLifecycle lifecycle = require(roundId);
        lifecycle.runOutBoard();
        return lifecycle.snapshot();
    }

    public RoundLifecycleSnapshot getState(UUID roundId) {
        return require(roundId).snapshot();
    }

    public void remove(UUID roundId) {
        lifecycles.remove(roundId);
    }

    private RoundLifecycle require(UUID roundId) {
        RoundLifecycle lifecycle = lifecycles.get(roundId);
        if (lifecycle == null) {
            throw new RoundLifecycleNotFoundException(roundId);
        }
        return lifecycle;
    }
}
