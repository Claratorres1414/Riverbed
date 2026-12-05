package com.project.riverbed.domain.betting;

import com.project.riverbed.domain.betting.exceptions.InvalidBettingActionException;
import com.project.riverbed.domain.betting.exceptions.NotPlayersTurnException;
import com.project.riverbed.domain.pot.Pot;
import com.project.riverbed.domain.wallet.InsufficientFundsException;
import com.project.riverbed.domain.wallet.TableWallets;
import com.project.riverbed.domain.wallet.WalletFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class BettingCycleTest {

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

    private BettingCycle newCycle(BettingStage stage, UUID starter) {
        return new BettingCycle(roundId, stage, List.of(ana, bruno, carla), starter, wallets, pot);
    }

    @Test
    @DisplayName("RF01, RF02, CA01: Apenas o jogador ativo pode agir durante sua vez")
    void shouldAllowOnlyActivePlayerToAct() {
        BettingCycle cycle = newCycle(BettingStage.PRE_FLOP, ana);

        assertEquals(ana, cycle.getActivePlayerId());
        assertEquals(ana, cycle.getCycleStarterPlayerId());

        assertThrows(NotPlayersTurnException.class, () -> cycle.check(bruno));
        assertThrows(NotPlayersTurnException.class, () -> cycle.fold(carla));
    }

    @Test
    @DisplayName("CA02, CA03, CA05, CA07, RF14, RF15: Todos dão Check, retorna ao iniciador e encerra etapa")
    void shouldCloseAfterAllCheckAndReturnToStarter() {
        BettingCycle cycle = newCycle(BettingStage.FLOP, bruno);

        assertEquals(bruno, cycle.getActivePlayerId());
        cycle.check(bruno);
        assertFalse(cycle.isFinished());

        assertEquals(carla, cycle.getActivePlayerId());
        cycle.check(carla);
        assertFalse(cycle.isFinished());

        // Após a última posição (carla), retorna ciclicamente ao primeiro jogador da sequência (ana)
        assertEquals(ana, cycle.getActivePlayerId());
        cycle.check(ana);

        assertTrue(cycle.isFinished());
        assertNull(cycle.getActivePlayerId());
        assertTrue(cycle.hasReturnedToCycleStarter());
        assertEquals(0L, pot.getTotal());
        assertEquals(3, cycle.getActions().size());
    }

    @Test
    @DisplayName("RF04, RF07, RF08, RF09, CA12: Bet e Call debitam carteiras e creditam pote corretamente")
    void shouldExecuteBetAndCallUpdatingWalletsAndPot() {
        BettingCycle cycle = newCycle(BettingStage.FLOP, ana);

        BettingActionRecord betRecord = cycle.bet(ana, 200);
        assertEquals(BettingActionType.BET, betRecord.actionType());
        assertEquals(200L, betRecord.amountPaid());
        assertEquals(200L, betRecord.totalBetInStage());
        assertEquals(200L, betRecord.potTotalAfterAction());

        assertEquals(bruno, cycle.getActivePlayerId());
        assertEquals(200L, cycle.getAmountToCall(bruno));
        cycle.call(bruno);

        assertEquals(carla, cycle.getActivePlayerId());
        cycle.call(carla);

        assertTrue(cycle.isFinished());
        assertTrue(cycle.hasReturnedToCycleStarter());
        assertEquals(600L, pot.getTotal());
        assertEquals(800L, wallets.balanceOf(ana));
        assertEquals(800L, wallets.balanceOf(bruno));
        assertEquals(800L, wallets.balanceOf(carla));
    }

    @Test
    @DisplayName("RF13, RF16, CA04, CA06, CA10: Raise reabre ações pendentes e exige novo ciclo até igualar")
    void shouldReopenCycleOnRaiseAndNotFinishWhilePendingActionsExist() {
        BettingCycle cycle = newCycle(BettingStage.TURN, ana);

        cycle.check(ana);
        assertFalse(cycle.hasPendingAction(ana));

        // Bruno aposta 100 -> Ana precisa voltar a agir e Bruno vira o iniciador deste ciclo
        cycle.bet(bruno, 100);
        assertEquals(bruno, cycle.getCycleStarterPlayerId());
        assertTrue(cycle.hasPendingAction(ana));
        assertTrue(cycle.hasPendingAction(carla));
        assertFalse(cycle.isFinished());

        // Carla faz Raise para 250 -> Bruno e Ana têm ações reabertas
        assertEquals(carla, cycle.getActivePlayerId());
        cycle.raiseTo(carla, 250);
        assertEquals(carla, cycle.getCycleStarterPlayerId());
        assertTrue(cycle.hasPendingAction(ana));
        assertTrue(cycle.hasPendingAction(bruno));
        assertFalse(cycle.hasPendingAction(carla));
        assertFalse(cycle.isFinished());

        // Ana iguala 250
        assertEquals(ana, cycle.getActivePlayerId());
        cycle.call(ana);
        assertFalse(cycle.hasPendingAction(ana));
        assertFalse(cycle.isFinished());

        // Bruno iguala pagando a diferença (250 - 100 = 150)
        assertEquals(bruno, cycle.getActivePlayerId());
        BettingActionRecord brunoCall = cycle.call(bruno);
        assertEquals(150L, brunoCall.amountPaid());
        assertEquals(250L, brunoCall.totalBetInStage());

        assertTrue(cycle.isFinished());
        assertTrue(cycle.hasReturnedToCycleStarter());
        assertEquals(750L, pot.getTotal());
        assertEquals(750L, wallets.balanceOf(ana));
        assertEquals(750L, wallets.balanceOf(bruno));
        assertEquals(750L, wallets.balanceOf(carla));
    }

    @Test
    @DisplayName("RF10, CA08: Fold exclui jogador das próximas ações e encerra rodada se restar apenas um")
    void shouldExcludeFoldedPlayerAndEndEarlyIfOnlyOneRemains() {
        BettingCycle cycle = newCycle(BettingStage.PRE_FLOP, ana);

        cycle.bet(ana, 100);
        cycle.fold(bruno);

        assertEquals(PlayerBettingStatus.FOLDED, cycle.getPlayerStatus(bruno));
        assertEquals(carla, cycle.getActivePlayerId());
        assertFalse(cycle.isFinished());

        cycle.fold(carla);

        assertTrue(cycle.isFinished());
        BettingStageResult result = cycle.getResult();
        assertTrue(result.roundDecidedByFold());
        assertEquals(List.of(ana), result.remainingPlayers());
        assertEquals(List.of(bruno, carla), result.foldedPlayers());
        assertEquals(100L, pot.getTotal());
    }

    @Test
    @DisplayName("RF10, CA08: Jogador que deu Fold não é chamado novamente em novo ciclo após Raise")
    void shouldNeverPromptFoldedPlayerEvenAfterRaise() {
        BettingCycle cycle = newCycle(BettingStage.FLOP, ana);

        cycle.fold(ana); // Iniciador deu Fold logo na primeira ação
        assertEquals(bruno, cycle.getActivePlayerId());
        assertEquals(bruno, cycle.getCycleStarterPlayerId());

        cycle.bet(bruno, 50);
        cycle.raiseTo(carla, 150);

        // Pula Ana (FOLDED) e vai direto para Bruno
        assertEquals(bruno, cycle.getActivePlayerId());
        cycle.call(bruno);

        assertTrue(cycle.isFinished());
        assertEquals(300L, pot.getTotal());
        assertEquals(List.of(bruno, carla), cycle.getResult().remainingPlayers());
    }

    @Test
    @DisplayName("RF11, RF12, CA09: All-in mantém jogador elegível ao pote e não solicita novas ações")
    void shouldHandleShortAllInAndFullAllInCorrectly() {
        TableWallets customWallets = new TableWallets(UUID.randomUUID(), new WalletFactory(1000));
        customWallets.initialize(List.of(ana, bruno, carla));
        // Carla fica com apenas 80 fichas (short stack)
        customWallets.debit(carla, 920);
        Pot roundPot = new Pot(roundId);

        BettingCycle cycle = new BettingCycle(
                roundId,
                BettingStage.TURN,
                List.of(ana, bruno, carla),
                ana,
                customWallets,
                roundPot
        );

        cycle.bet(ana, 200);
        cycle.raiseTo(bruno, 400);

        // Carla vai All-in com 80 (< 400): não deve reabrir ações para Ana/Bruno além do Raise já aberto para Ana
        BettingActionRecord allInRecord = cycle.allIn(carla);
        assertEquals(80L, allInRecord.amountPaid());
        assertEquals(PlayerBettingStatus.ALL_IN, cycle.getPlayerStatus(carla));
        assertEquals(0L, customWallets.balanceOf(carla));
        assertEquals(400L, cycle.getHighestBet());

        // Próximo ativo pendente é Ana; Bruno não precisa agir de novo pois já está em 400
        assertEquals(ana, cycle.getActivePlayerId());
        cycle.call(ana);

        assertTrue(cycle.isFinished());
        BettingStageResult result = cycle.getResult();
        assertEquals(List.of(ana, bruno, carla), result.remainingPlayers());
        assertEquals(List.of(carla), result.allInPlayers());
        assertEquals(List.of(ana, bruno), result.activePlayers());
        assertTrue(result.canContinueBettingInNextStages());
        assertEquals(880L, roundPot.getTotal());
    }

    @Test
    @DisplayName("CA10, CA09: All-in que aumenta a aposta máxima reabre ações dos jogadores ativos")
    void shouldReopenActivePlayersWhenAllInIncreasesHighestBet() {
        TableWallets customWallets = new TableWallets(UUID.randomUUID(), new WalletFactory(500));
        customWallets.initialize(List.of(ana, bruno, carla));
        Pot roundPot = new Pot(roundId);

        BettingCycle cycle = new BettingCycle(
                roundId,
                BettingStage.RIVER,
                List.of(ana, bruno, carla),
                ana,
                customWallets,
                roundPot
        );

        cycle.bet(ana, 100);
        // Bruno vai All-in com 500 (> 100)
        cycle.allIn(bruno);
        assertEquals(500L, cycle.getHighestBet());
        assertTrue(cycle.hasPendingAction(ana));
        assertTrue(cycle.hasPendingAction(carla));
        assertEquals(PlayerBettingStatus.ALL_IN, cycle.getPlayerStatus(bruno));

        cycle.call(carla); // Carla paga 500 e também zera saldo -> ALL_IN
        assertEquals(PlayerBettingStatus.ALL_IN, cycle.getPlayerStatus(carla));

        assertEquals(ana, cycle.getActivePlayerId());
        cycle.call(ana); // Ana paga os 400 restantes e também fica ALL_IN

        assertTrue(cycle.isFinished());
        assertEquals(1500L, roundPot.getTotal());
        assertFalse(cycle.getResult().canContinueBettingInNextStages());
        assertEquals(3, cycle.getResult().remainingPlayers().size());
    }

    @Test
    @DisplayName("RF05, CA11: Deve rejeitar apostas acima do saldo e combinações inválidas sem alterar pote/carteira")
    void shouldValidateInvalidActionsAndInsufficientFunds() {
        BettingCycle cycle = newCycle(BettingStage.PRE_FLOP, ana);

        // Não há aposta aberta para Call ou Raise
        assertThrows(InvalidBettingActionException.class, () -> cycle.call(ana));
        assertThrows(InvalidBettingActionException.class, () -> cycle.raiseTo(ana, 100));
        assertThrows(InvalidBettingActionException.class, () -> cycle.bet(ana, 0));

        // Bet acima do saldo (1000)
        assertThrows(InsufficientFundsException.class, () -> cycle.bet(ana, 1001));
        assertEquals(0L, pot.getTotal());
        assertEquals(1000L, wallets.balanceOf(ana));
        assertEquals(ana, cycle.getActivePlayerId());

        // Bet válido
        cycle.bet(ana, 200);

        // Bruno não pode dar Check nem Bet nem Raise <= 200 nem Raise > saldo
        assertThrows(InvalidBettingActionException.class, () -> cycle.check(bruno));
        assertThrows(InvalidBettingActionException.class, () -> cycle.bet(bruno, 200));
        assertThrows(InvalidBettingActionException.class, () -> cycle.raiseTo(bruno, 200));
        assertThrows(InsufficientFundsException.class, () -> cycle.raiseTo(bruno, 1001));

        assertEquals(200L, pot.getTotal());
        assertEquals(1000L, wallets.balanceOf(bruno));
        assertEquals(bruno, cycle.getActivePlayerId());
    }
}
