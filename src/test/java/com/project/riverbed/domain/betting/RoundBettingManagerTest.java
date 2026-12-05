package com.project.riverbed.domain.betting;

import com.project.riverbed.domain.betting.exceptions.InvalidBettingActionException;
import com.project.riverbed.domain.pot.Pot;
import com.project.riverbed.domain.wallet.TableWallets;
import com.project.riverbed.domain.wallet.WalletFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RoundBettingManagerTest {

    private final UUID roundId = UUID.randomUUID();
    private final UUID ana = UUID.randomUUID();
    private final UUID bruno = UUID.randomUUID();
    private final UUID carla = UUID.randomUUID();

    private TableWallets wallets;
    private Pot pot;

    @BeforeEach
    void setUp() {
        wallets = new TableWallets(UUID.randomUUID(), new WalletFactory(1000));
        wallets.initialize(List.of(ana, bruno, carla));
        pot = new Pot(roundId);
    }

    @Test
    @DisplayName("RF17: Deve gerenciar as quatro etapas do Texas Hold'em preservando Fold/All-in e acumulando pote")
    void shouldManageAllFourBettingStages() {
        RoundBettingManager manager = new RoundBettingManager(
                roundId,
                List.of(ana, bruno, carla),
                ana,
                wallets,
                pot
        );

        // 1. PRE_FLOP
        assertEquals(BettingStage.PRE_FLOP, manager.getCurrentStage());
        manager.executeAction(ana, BettingActionType.BET, 50);
        manager.executeAction(bruno, BettingActionType.CALL, 0);
        manager.executeAction(carla, BettingActionType.FOLD, 0);

        BettingStageResult preFlopResult = manager.getCurrentStageResult();
        assertEquals(BettingStageStatus.ENCERRADA, preFlopResult.status());
        assertEquals(100L, preFlopResult.potTotal());
        assertEquals(List.of(ana, bruno), preFlopResult.remainingPlayers());
        assertTrue(manager.canAdvanceToNextStage());

        // 2. FLOP (Carla não participa mais; apostas da etapa reiniciam zeradas)
        BettingStageResult flopStart = manager.advanceToNextStage();
        assertEquals(BettingStage.FLOP, flopStart.stage());
        assertEquals(BettingStageStatus.EM_ANDAMENTO, flopStart.status());
        assertEquals(0L, manager.getCurrentCycle().getHighestBet());

        manager.executeAction(ana, BettingActionType.CHECK, 0);
        manager.executeAction(bruno, BettingActionType.CHECK, 0);
        assertEquals(BettingStageStatus.ENCERRADA, manager.getCurrentStageResult().status());

        // 3. TURN
        manager.advanceToNextStage();
        assertEquals(BettingStage.TURN, manager.getCurrentStage());
        manager.executeAction(ana, BettingActionType.BET, 150);
        manager.executeAction(bruno, BettingActionType.CALL, 0);

        // 4. RIVER
        manager.advanceToNextStage();
        assertEquals(BettingStage.RIVER, manager.getCurrentStage());
        manager.executeAction(ana, BettingActionType.CHECK, 0);
        manager.executeAction(bruno, BettingActionType.BET, 200);
        manager.executeAction(ana, BettingActionType.CALL, 0);

        assertTrue(manager.isRoundBettingFinished());
        assertFalse(manager.canAdvanceToNextStage());
        assertEquals(4, manager.getCompletedStageResults().size());
        assertEquals(800L, pot.getTotal());
        assertEquals(600L, wallets.balanceOf(ana));
        assertEquals(600L, wallets.balanceOf(bruno));
        assertEquals(1000L, wallets.balanceOf(carla));
    }

    @Test
    @DisplayName("Não deve permitir avançar etapa se a etapa atual ainda estiver em andamento ou decidida por Fold")
    void shouldRejectInvalidStageTransitions() {
        RoundBettingManager manager = new RoundBettingManager(
                roundId,
                List.of(ana, bruno),
                ana,
                wallets,
                pot
        );

        assertThrows(InvalidBettingActionException.class, manager::advanceToNextStage);

        manager.executeAction(ana, BettingActionType.BET, 100);
        manager.executeAction(bruno, BettingActionType.FOLD, 0);

        assertTrue(manager.isRoundBettingFinished());
        assertFalse(manager.canAdvanceToNextStage());
        assertThrows(InvalidBettingActionException.class, manager::advanceToNextStage);
    }

    @Test
    @DisplayName("CA09, RF11: Deve manter jogadores All-in elegíveis nas etapas seguintes sem exigir novas ações")
    void shouldCarryOverAllInPlayersAcrossStagesWithoutPromptingAgain() {
        TableWallets customWallets = new TableWallets(UUID.randomUUID(), new WalletFactory(1000));
        customWallets.initialize(List.of(ana, bruno, carla));
        customWallets.debit(ana, 900); // Ana fica com 100
        Pot roundPot = new Pot(roundId);

        RoundBettingManager manager = new RoundBettingManager(
                roundId,
                List.of(ana, bruno, carla),
                ana,
                customWallets,
                roundPot
        );

        manager.executeAction(ana, BettingActionType.ALL_IN, 0);
        manager.executeAction(bruno, BettingActionType.CALL, 0);
        manager.executeAction(carla, BettingActionType.CALL, 0);

        BettingStageResult preFlop = manager.getCurrentStageResult();
        assertEquals(BettingStageStatus.ENCERRADA, preFlop.status());
        assertEquals(List.of(ana), preFlop.allInPlayers());
        assertEquals(List.of(bruno, carla), preFlop.activePlayers());
        assertTrue(preFlop.canContinueBettingInNextStages());

        BettingStageResult flop = manager.advanceToNextStage();
        assertEquals(BettingStage.FLOP, flop.stage());
        assertEquals(BettingStageStatus.EM_ANDAMENTO, flop.status());
        // Ana está em All-in, portanto o FLOP começa direto no próximo ativo (Bruno)
        assertEquals(bruno, manager.getCurrentCycle().getActivePlayerId());

        manager.executeAction(bruno, BettingActionType.CHECK, 0);
        manager.executeAction(carla, BettingActionType.CHECK, 0);

        assertEquals(BettingStageStatus.ENCERRADA, manager.getCurrentStageResult().status());
        assertEquals(List.of(ana, bruno, carla), manager.getCurrentStageResult().remainingPlayers());
    }
}
