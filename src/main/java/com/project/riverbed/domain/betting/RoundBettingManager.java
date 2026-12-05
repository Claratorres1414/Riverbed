package com.project.riverbed.domain.betting;

import com.project.riverbed.domain.betting.exceptions.InvalidBettingActionException;
import com.project.riverbed.domain.pot.Pot;
import com.project.riverbed.domain.wallet.TableWallets;

import java.util.*;

/**
 * Coordena as quatro etapas de apostas do Texas Hold'em (PRE_FLOP, FLOP, TURN, RIVER) em uma rodada,
 * preservando desistências (Fold) e jogadores em All-in entre etapas e expondo o resultado de cada etapa (RF17).
 */
public final class RoundBettingManager {

    private final UUID roundId;
    private final List<UUID> playerOrder;
    private final UUID startingPlayerId;
    private final TableWallets wallets;
    private final Pot pot;
    private final Map<BettingStage, BettingStageResult> completedStageResults = new EnumMap<>(BettingStage.class);

    private BettingStage currentStage;
    private BettingCycle currentCycle;

    public RoundBettingManager(
            UUID roundId,
            List<UUID> playerOrder,
            UUID startingPlayerId,
            TableWallets wallets,
            Pot pot
    ) {
        this.roundId = Objects.requireNonNull(roundId, "A rodada é obrigatória.");
        this.playerOrder = List.copyOf(Objects.requireNonNull(playerOrder, "A ordem de jogadores é obrigatória."));
        this.startingPlayerId = Objects.requireNonNull(startingPlayerId, "O jogador inicial é obrigatório.");
        this.wallets = Objects.requireNonNull(wallets, "As carteiras da mesa são obrigatórias.");
        this.pot = Objects.requireNonNull(pot, "O pote é obrigatório.");

        this.currentStage = BettingStage.PRE_FLOP;
        this.currentCycle = new BettingCycle(
                roundId,
                BettingStage.PRE_FLOP,
                this.playerOrder,
                this.startingPlayerId,
                this.wallets,
                this.pot
        );
        syncCompletedResult();
    }

    public BettingActionRecord executeAction(UUID playerId, BettingActionType actionType, long amount) {
        BettingActionRecord record = currentCycle.executeAction(playerId, actionType, amount);
        syncCompletedResult();
        return record;
    }

    /**
     * Avança para a próxima etapa de apostas após o encerramento da etapa atual,
     * mantendo Fold e All-in da etapa anterior e zerando apenas as apostas da etapa.
     */
    public BettingStageResult advanceToNextStage() {
        if (!currentCycle.isFinished()) {
            throw new InvalidBettingActionException(
                    "Não é possível avançar: a etapa " + currentStage + " ainda está em andamento."
            );
        }

        BettingStageResult previousResult = currentCycle.getResult();
        if (previousResult.roundDecidedByFold()) {
            throw new InvalidBettingActionException(
                    "Não é possível avançar etapas: a rodada já foi decidida por desistência."
            );
        }

        BettingStage nextStage = currentStage.next()
                .orElseThrow(() -> new InvalidBettingActionException(
                        "Não há próxima etapa após " + currentStage + "."
                ));

        Map<UUID, PlayerBettingStatus> carriedStatuses = new LinkedHashMap<>();
        for (UUID playerId : playerOrder) {
            carriedStatuses.put(playerId, currentCycle.getPlayerStatus(playerId));
        }

        this.currentStage = nextStage;
        this.currentCycle = new BettingCycle(
                roundId,
                nextStage,
                playerOrder,
                startingPlayerId,
                wallets,
                pot,
                carriedStatuses
        );
        syncCompletedResult();
        return currentCycle.getResult();
    }

    private void syncCompletedResult() {
        if (currentCycle.isFinished()) {
            completedStageResults.put(currentStage, currentCycle.getResult());
        }
    }

    public boolean canAdvanceToNextStage() {
        return currentCycle.isFinished()
                && currentStage.next().isPresent()
                && !currentCycle.getResult().roundDecidedByFold();
    }

    public boolean isRoundBettingFinished() {
        if (!currentCycle.isFinished()) {
            return false;
        }
        BettingStageResult result = currentCycle.getResult();
        return currentStage == BettingStage.RIVER
                || result.roundDecidedByFold()
                || !result.canContinueBettingInNextStages();
    }

    public UUID getRoundId() {
        return roundId;
    }

    public BettingStage getCurrentStage() {
        return currentStage;
    }

    public BettingCycle getCurrentCycle() {
        return currentCycle;
    }

    public BettingStageResult getCurrentStageResult() {
        return currentCycle.getResult();
    }

    public Map<BettingStage, BettingStageResult> getCompletedStageResults() {
        return Collections.unmodifiableMap(new EnumMap<>(completedStageResults));
    }

    public List<BettingActionRecord> getAllActions() {
        List<BettingActionRecord> allActions = new ArrayList<>();
        for (BettingStage stage : BettingStage.values()) {
            if (stage == currentStage) {
                allActions.addAll(currentCycle.getActions());
            } else {
                BettingStageResult result = completedStageResults.get(stage);
                if (result != null) {
                    allActions.addAll(result.actions());
                }
            }
        }
        return List.copyOf(allActions);
    }
}
