package com.project.riverbed.domain.betting;

import com.project.riverbed.domain.betting.exceptions.BettingCycleNotFoundException;
import com.project.riverbed.domain.pot.Pot;
import com.project.riverbed.domain.wallet.TableWallets;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Serviço de aplicação para gerenciar ciclos de apostas ativos por rodada.
 */
@Service
public class BettingService {

    private final Map<UUID, RoundBettingManager> managersByRound = new ConcurrentHashMap<>();

    public BettingStageResult startRoundBetting(
            UUID roundId,
            List<UUID> playerOrder,
            UUID startingPlayerId,
            TableWallets wallets,
            Pot pot
    ) {
        RoundBettingManager manager = new RoundBettingManager(
                roundId,
                playerOrder,
                startingPlayerId,
                wallets,
                pot
        );
        managersByRound.put(roundId, manager);
        return manager.getCurrentStageResult();
    }


    public BettingStageResult startRoundBetting(
            UUID roundId,
            List<UUID> playerOrder,
            Map<BettingStage, UUID> startingPlayerByStage,
            TableWallets wallets,
            Pot pot
    ) {
        RoundBettingManager manager = new RoundBettingManager(
                roundId, playerOrder, startingPlayerByStage, wallets, pot
        );
        managersByRound.put(roundId, manager);
        return manager.getCurrentStageResult();
    }

    public BettingActionRecord executeAction(
            UUID roundId,
            UUID playerId,
            BettingActionType actionType,
            long amount
    ) {
        return requireManager(roundId).executeAction(playerId, actionType, amount);
    }

    public BettingStageResult advanceToNextStage(UUID roundId) {
        return requireManager(roundId).advanceToNextStage();
    }

    public BettingStageResult getCurrentStageResult(UUID roundId) {
        return requireManager(roundId).getCurrentStageResult();
    }

    public UUID getActivePlayerId(UUID roundId) {
        return requireManager(roundId).getCurrentCycle().getActivePlayerId();
    }

    public boolean isRoundBettingFinished(UUID roundId) {
        return requireManager(roundId).isRoundBettingFinished();
    }

    public void removeRound(UUID roundId) {
        managersByRound.remove(roundId);
    }

    private RoundBettingManager requireManager(UUID roundId) {
        RoundBettingManager manager = managersByRound.get(roundId);
        if (manager == null) {
            throw new BettingCycleNotFoundException(roundId);
        }
        return manager;
    }
}
