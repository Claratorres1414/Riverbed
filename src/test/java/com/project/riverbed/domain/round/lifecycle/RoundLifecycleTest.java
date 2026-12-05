package com.project.riverbed.domain.round.lifecycle;

import com.project.riverbed.domain.card.entitys.Card;
import com.project.riverbed.domain.card.enums.Rank;
import com.project.riverbed.domain.card.enums.Suit;
import com.project.riverbed.domain.round.exceptions.PlayerNotInRoundException;
import com.project.riverbed.domain.round.lifecycle.exceptions.InvalidRoundStateException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RoundLifecycleTest {

    private final UUID roundId = UUID.randomUUID();
    private final UUID p1 = UUID.randomUUID();
    private final UUID p2 = UUID.randomUUID();
    private final UUID p3 = UUID.randomUUID();

    private FakeDealer dealer;
    private RoundLifecycle lifecycle;

    @BeforeEach
    void setUp() {
        dealer = new FakeDealer();
        lifecycle = new RoundLifecycle(
                roundId, List.of(p1, p2, p3), dealer, new AllActivePlayersActedPolicy()
        );
    }

    // ---------- início da rodada (RF01, RF03, CA01, CA02) ----------

    @Test
    void shouldStartInPreFlopWithoutCommunityCards() {
        assertEquals(RoundPhase.PRE_FLOP, lifecycle.getPhase());
        assertTrue(lifecycle.getCommunityCards().isEmpty());
        assertTrue(dealer.requests.isEmpty());
        assertFalse(lifecycle.isAwaitingWinnerVerification());
    }

    @Test
    void shouldStartWithAllPlayersActiveAndPending() {
        assertEquals(List.of(p1, p2, p3), lifecycle.getActivePlayers());
        assertEquals(List.of(p1, p2, p3), lifecycle.getPendingPlayers());
        assertTrue(lifecycle.getFoldedPlayers().isEmpty());
    }

    @Test
    void shouldRejectInvalidPlayerLists() {
        AllActivePlayersActedPolicy policy = new AllActivePlayersActedPolicy();

        assertThrows(IllegalArgumentException.class,
                () -> new RoundLifecycle(roundId, List.of(p1), dealer, policy));
        assertThrows(IllegalArgumentException.class,
                () -> new RoundLifecycle(roundId, List.of(p1, p1), dealer, policy));
        assertThrows(NullPointerException.class,
                () -> new RoundLifecycle(roundId, null, dealer, policy));
    }

    // ---------- distribuição de cartas (RF04–RF06, CA03–CA05) ----------

    @Test
    void shouldDealExactlyThreeCardsWhenMovingToFlop() {
        completePreFlop();

        assertEquals(RoundPhase.FLOP, lifecycle.getPhase());
        assertEquals(3, lifecycle.getCommunityCards().size());
        assertEquals(List.of(3), dealer.requests);
    }

    @Test
    void shouldDealExactlyOneCardWhenMovingToTurn() {
        completePreFlop();
        completeStage();

        assertEquals(RoundPhase.TURN, lifecycle.getPhase());
        assertEquals(4, lifecycle.getCommunityCards().size());
        assertEquals(List.of(3, 1), dealer.requests);
    }

    @Test
    void shouldDealExactlyOneCardWhenMovingToRiver() {
        completePreFlop();
        completeStage();
        completeStage();

        assertEquals(RoundPhase.RIVER, lifecycle.getPhase());
        assertEquals(5, lifecycle.getCommunityCards().size());
        assertEquals(List.of(3, 1, 1), dealer.requests);
    }

    @Test
    void shouldKeepFlopCardsWhenDealingTurnAndRiver() {
        completePreFlop();
        List<Card> flop = lifecycle.getCommunityCards();

        completeStage();
        completeStage();

        assertEquals(flop, lifecycle.getCommunityCards().subList(0, 3));
    }

    @Test
    void shouldNeverPutDuplicateCardsOnTheTable() {
        completeAllBettingStages();

        Set<String> keys = new HashSet<>();
        for (Card card : lifecycle.getCommunityCards()) {
            assertTrue(keys.add(card.getSuit() + "_" + card.getRank()));
        }
        assertEquals(5, keys.size());
    }

    // ---------- sequência e estado final (RF02, RF07, RF13, CA06, CA10) ----------

    @Test
    void shouldFollowPreFlopFlopTurnRiverShowdownSequence() {
        List<RoundPhase> visited = new ArrayList<>();
        visited.add(lifecycle.getPhase());

        for (int i = 0; i < 4; i++) {
            completeStage();
            visited.add(lifecycle.getPhase());
        }

        assertEquals(List.of(
                RoundPhase.PRE_FLOP, RoundPhase.FLOP, RoundPhase.TURN,
                RoundPhase.RIVER, RoundPhase.SHOWDOWN
        ), visited);
    }

    @Test
    void shouldHaveExactlyFourBettingPhases() {
        int bettingPhases = (int) java.util.Arrays.stream(RoundPhase.values())
                .filter(RoundPhase::isBettingPhase)
                .count();

        assertEquals(4, bettingPhases);
        assertFalse(RoundPhase.SHOWDOWN.isBettingPhase());
    }

    @Test
    void shouldEnterWinnerVerificationAfterRiver() {
        completeAllBettingStages();

        assertEquals(RoundPhase.SHOWDOWN, lifecycle.getPhase());
        assertTrue(lifecycle.isAwaitingWinnerVerification());
        assertFalse(lifecycle.isDecidedByFold());
        assertTrue(lifecycle.getPendingPlayers().isEmpty());
        assertEquals(5, lifecycle.getCommunityCards().size());
    }

    // ---------- conclusão de etapa (RF08, CA07, CA09) ----------

    @Test
    void shouldNotCloseStageWhileActivePlayersHavePendingActions() {
        lifecycle.playerActed(p1);
        lifecycle.playerActed(p2);

        assertEquals(RoundPhase.PRE_FLOP, lifecycle.getPhase());
        assertEquals(List.of(p3), lifecycle.getPendingPlayers());
        assertTrue(lifecycle.getCommunityCards().isEmpty());
    }

    @Test
    void shouldAdvanceAutomaticallyWhenLastPendingPlayerActs() {
        lifecycle.playerActed(p1);
        lifecycle.playerActed(p2);
        lifecycle.playerActed(p3);

        assertEquals(RoundPhase.FLOP, lifecycle.getPhase());
    }

    @Test
    void shouldResetPendingPlayersWhenNewStageStarts() {
        completePreFlop();

        assertEquals(List.of(p1, p2, p3), lifecycle.getPendingPlayers());
        assertTrue(lifecycle.getPlayersWhoActed().isEmpty());
    }

    @Test
    void shouldRejectExplicitAdvanceWhileStageIsIncomplete() {
        lifecycle.playerActed(p1);

        assertThrows(InvalidRoundStateException.class, () -> lifecycle.advance());
        assertEquals(RoundPhase.PRE_FLOP, lifecycle.getPhase());
    }

    @Test
    void shouldRejectSecondActionOfSamePlayerInTheSameStage() {
        lifecycle.playerActed(p1);

        assertThrows(InvalidRoundStateException.class, () -> lifecycle.playerActed(p1));
    }

    @Test
    void shouldAllowSamePlayerToActAgainInTheNextStage() {
        completePreFlop();

        assertDoesNotThrow(() -> lifecycle.playerActed(p1));
    }

    // ---------- desistências (RF09, CA08) ----------

    @Test
    void shouldIgnoreFoldedPlayersWhenCheckingStageCompletion() {
        lifecycle.playerFolded(p3);
        lifecycle.playerActed(p1);
        lifecycle.playerActed(p2);

        assertEquals(RoundPhase.FLOP, lifecycle.getPhase());
        assertEquals(List.of(p1, p2), lifecycle.getActivePlayers());
        assertEquals(List.of(p3), lifecycle.getFoldedPlayers());
    }

    @Test
    void shouldCloseStageWhenFoldRemovesTheLastPendingPlayer() {
        lifecycle.playerActed(p1);
        lifecycle.playerActed(p2);

        lifecycle.playerFolded(p3);

        assertEquals(RoundPhase.FLOP, lifecycle.getPhase());
    }

    @Test
    void shouldNotKeepFoldedPlayerAsHavingActed() {
        lifecycle.playerActed(p1);
        lifecycle.playerFolded(p1);

        assertFalse(lifecycle.getPlayersWhoActed().contains(p1));
        assertFalse(lifecycle.getPendingPlayers().contains(p1));
    }

    @Test
    void shouldKeepFoldedPlayerOutOfFollowingStages() {
        lifecycle.playerFolded(p2);
        lifecycle.playerActed(p1);
        lifecycle.playerActed(p3);

        assertEquals(RoundPhase.FLOP, lifecycle.getPhase());
        assertEquals(List.of(p1, p3), lifecycle.getPendingPlayers());
    }

    @Test
    void shouldRejectActionsFromFoldedPlayer() {
        lifecycle.playerFolded(p1);

        assertThrows(InvalidRoundStateException.class, () -> lifecycle.playerActed(p1));
        assertThrows(InvalidRoundStateException.class, () -> lifecycle.playerFolded(p1));
    }

    @Test
    void shouldGoStraightToWinnerVerificationWhenOnlyOnePlayerRemains() {
        lifecycle.playerFolded(p1);
        lifecycle.playerFolded(p2);

        assertEquals(RoundPhase.SHOWDOWN, lifecycle.getPhase());
        assertTrue(lifecycle.isAwaitingWinnerVerification());
        assertTrue(lifecycle.isDecidedByFold());
        assertEquals(List.of(p3), lifecycle.getActivePlayers());
        assertTrue(dealer.requests.isEmpty());
    }

    @Test
    void shouldAdvanceThroughAllStagesWithOnlyTwoPlayersLeft() {
        lifecycle.playerFolded(p3);

        completeStage();
        completeStage();
        completeStage();
        completeStage();

        assertEquals(RoundPhase.SHOWDOWN, lifecycle.getPhase());
        assertFalse(lifecycle.isDecidedByFold());
        assertEquals(5, lifecycle.getCommunityCards().size());
    }

    // ---------- transições inválidas (CA11) ----------

    @Test
    void shouldRejectActionsAfterWinnerVerificationStarts() {
        completeAllBettingStages();

        assertThrows(InvalidRoundStateException.class, () -> lifecycle.playerActed(p1));
        assertThrows(InvalidRoundStateException.class, () -> lifecycle.playerFolded(p1));
        assertThrows(InvalidRoundStateException.class, () -> lifecycle.advance());
        assertEquals(RoundPhase.SHOWDOWN, lifecycle.getPhase());
    }

    @Test
    void shouldHaveNoNextStateAfterShowdown() {
        assertThrows(InvalidRoundStateException.class, () -> new ShowdownState().next());
    }

    @Test
    void shouldLinkStatesOnlyForward() {
        assertEquals(RoundPhase.FLOP, new PreFlopState().next().phase());
        assertEquals(RoundPhase.TURN, new FlopState().next().phase());
        assertEquals(RoundPhase.RIVER, new TurnState().next().phase());
        assertEquals(RoundPhase.SHOWDOWN, new RiverState().next().phase());
    }

    @Test
    void shouldNotDealMoreThanFiveCommunityCards() {
        completeAllBettingStages();

        assertThrows(InvalidRoundStateException.class, () -> lifecycle.dealCommunityCards(1));
        assertEquals(5, lifecycle.getCommunityCards().size());
    }

    @Test
    void shouldNotDealCommunityCardsTwiceForTheSamePhase() {
        completePreFlop();

        assertThrows(InvalidRoundStateException.class, () -> lifecycle.dealCommunityCards(3));
        assertEquals(3, lifecycle.getCommunityCards().size());
        assertEquals(List.of(3), dealer.requests);
    }

    @Test
    void shouldNotDealCommunityCardsDuringPreFlop() {
        assertThrows(InvalidRoundStateException.class, () -> lifecycle.dealCommunityCards(3));
        assertTrue(lifecycle.getCommunityCards().isEmpty());
        assertTrue(dealer.requests.isEmpty());
    }

    @Test
    void shouldRejectPlayerThatDoesNotParticipateInTheRound() {
        UUID stranger = UUID.randomUUID();

        assertThrows(PlayerNotInRoundException.class, () -> lifecycle.playerActed(stranger));
        assertThrows(PlayerNotInRoundException.class, () -> lifecycle.playerFolded(stranger));
    }

    @Test
    void shouldRollBackTransitionWhenDealerReturnsWrongAmountOfCards() {
        dealer.returnWrongAmount = true;
        lifecycle.playerActed(p1);
        lifecycle.playerActed(p2);

        assertThrows(IllegalStateException.class, () -> lifecycle.playerActed(p3));

        assertEquals(RoundPhase.PRE_FLOP, lifecycle.getPhase());
        assertTrue(lifecycle.getCommunityCards().isEmpty());
        assertEquals(List.of(p1, p2, p3), lifecycle.getPlayersWhoActed());
    }

    @Test
    void shouldRejectDealerThatReturnsCardAlreadyOnTheTable() {
        completePreFlop();
        dealer.repeatLastDealtCard = true;

        lifecycle.playerActed(p1);
        lifecycle.playerActed(p2);
        assertThrows(IllegalStateException.class, () -> lifecycle.playerActed(p3));

        assertEquals(RoundPhase.FLOP, lifecycle.getPhase());
        assertEquals(3, lifecycle.getCommunityCards().size());
    }

    // ---------- integração futura com apostas (RF10) ----------

    @Test
    void shouldAllowPluggingAnotherCompletionPolicyWithoutChangingTheLifecycle() {
        ControllablePolicy policy = new ControllablePolicy();
        RoundLifecycle custom = new RoundLifecycle(roundId, List.of(p1, p2), dealer, policy);

        custom.playerActed(p1);
        custom.playerActed(p2);
        assertEquals(RoundPhase.PRE_FLOP, custom.getPhase());
        assertTrue(custom.getPendingPlayers().isEmpty());

        assertThrows(InvalidRoundStateException.class, custom::advance);

        policy.betsEqualized = true;
        custom.advance();

        assertEquals(RoundPhase.FLOP, custom.getPhase());
    }

    // ---------- consulta de estado (RF12) ----------

    @Test
    void shouldExposeSnapshotWithPhaseCardsAndPlayers() {
        lifecycle.playerFolded(p3);
        lifecycle.playerActed(p1);
        RoundLifecycleSnapshot snapshot = lifecycle.snapshot();

        assertEquals(roundId, snapshot.roundId());
        assertEquals(RoundPhase.PRE_FLOP, snapshot.phase());
        assertTrue(snapshot.communityCards().isEmpty());
        assertEquals(List.of(p1, p2), snapshot.activePlayers());
        assertEquals(List.of(p3), snapshot.foldedPlayers());
        assertEquals(List.of(p2), snapshot.pendingPlayers());
        assertFalse(snapshot.awaitingWinnerVerification());
        assertFalse(snapshot.decidedByFold());
    }

    @Test
    void shouldReturnDefensiveCopies() {
        completePreFlop();

        assertThrows(UnsupportedOperationException.class,
                () -> lifecycle.getCommunityCards().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> lifecycle.getActivePlayers().clear());
    }

    // ---------- helpers ----------

    private void completePreFlop() {
        completeStage();
    }

    private void completeStage() {
        for (UUID playerId : lifecycle.getPendingPlayers()) {
            lifecycle.playerActed(playerId);
        }
    }

    private void completeAllBettingStages() {
        for (int i = 0; i < 4; i++) {
            completeStage();
        }
    }

    private static final class ControllablePolicy implements StageCompletionPolicy {
        boolean betsEqualized = false;

        @Override
        public boolean isStageComplete(RoundLifecycle lifecycle) {
            return lifecycle.getPendingPlayers().isEmpty() && betsEqualized;
        }
    }

    private static final class FakeDealer implements CommunityCardDealer {
        final List<Integer> requests = new ArrayList<>();
        final List<Card> deck = new ArrayList<>();
        boolean returnWrongAmount = false;
        boolean repeatLastDealtCard = false;
        private Card lastDealt;

        FakeDealer() {
            for (Suit suit : Suit.values()) {
                for (Rank rank : Rank.values()) {
                    deck.add(Card.builder().suit(suit).rank(rank).build());
                }
            }
        }

        @Override
        public List<Card> deal(UUID roundId, int quantity) {
            if (returnWrongAmount) {
                return List.of();
            }
            if (repeatLastDealtCard) {
                return List.of(lastDealt);
            }
            requests.add(quantity);
            List<Card> dealt = new ArrayList<>();
            for (int i = 0; i < quantity; i++) {
                dealt.add(deck.removeLast());
            }
            lastDealt = dealt.getLast();
            return dealt;
        }
    }
}
