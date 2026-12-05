package com.project.riverbed.domain.betting;

import com.project.riverbed.domain.betting.exceptions.BettingCycleNotFoundException;
import com.project.riverbed.domain.pot.Pot;
import com.project.riverbed.domain.wallet.TableWallets;
import com.project.riverbed.domain.wallet.WalletFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class BettingFacadeTest {

    @Test
    @DisplayName("Deve orquestrar o ciclo de apostas por rodada via BettingFacade e BettingService")
    void shouldOrchestrateBettingThroughFacade() {
        BettingFacade facade = new BettingFacade(new BettingService());

        UUID roundId = UUID.randomUUID();
        UUID ana = UUID.randomUUID();
        UUID bruno = UUID.randomUUID();

        TableWallets wallets = new TableWallets(UUID.randomUUID(), new WalletFactory(500));
        wallets.initialize(List.of(ana, bruno));
        Pot pot = new Pot(roundId);

        BettingStageResult initial = facade.startRoundBetting(roundId, List.of(ana, bruno), ana, wallets, pot);
        assertEquals(BettingStage.PRE_FLOP, initial.stage());
        assertEquals(ana, facade.getActivePlayerId(roundId));

        facade.executeAction(roundId, ana, BettingActionType.BET, 100);
        assertEquals(bruno, facade.getActivePlayerId(roundId));
        assertFalse(facade.isRoundBettingFinished(roundId));

        facade.executeAction(roundId, bruno, BettingActionType.CALL, 0);
        BettingStageResult result = facade.getCurrentStageResult(roundId);
        assertEquals(BettingStageStatus.ENCERRADA, result.status());
        assertEquals(200L, result.potTotal());

        BettingStageResult flop = facade.advanceToNextStage(roundId);
        assertEquals(BettingStage.FLOP, flop.stage());
        assertEquals(ana, facade.getActivePlayerId(roundId));

        facade.removeRound(roundId);
        assertThrows(BettingCycleNotFoundException.class, () -> facade.getCurrentStageResult(roundId));
    }
}
