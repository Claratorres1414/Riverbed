package com.project.riverbed.domain.round;

import com.project.riverbed.domain.card.entitys.Card;
import com.project.riverbed.domain.card.enums.Rank;
import com.project.riverbed.domain.card.enums.Suit;
import com.project.riverbed.domain.game.GamePlayer;
import com.project.riverbed.domain.hand.entitys.RoundHandEvaluation;
import com.project.riverbed.domain.hand.enums.HandRank;
import com.project.riverbed.domain.hand.repositorys.RoundHandEvaluationRepository;
import com.project.riverbed.domain.hand.result.EvaluatedCard;
import com.project.riverbed.domain.hand.result.HandEvaluation;
import com.project.riverbed.domain.hand.service.HandComparator;
import com.project.riverbed.domain.hand.service.HandEvaluatorService;
import com.project.riverbed.domain.round.entitys.Round;
import com.project.riverbed.domain.round.services.RoundWinnerDeterminationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoundWinnerDeterminationServiceTest {

    @Mock
    private HandEvaluatorService handEvaluatorService;

    @Mock
    private HandComparator handComparator;

    @Mock
    private RoundHandEvaluationRepository roundHandEvaluationRepository;

    @InjectMocks
    private RoundWinnerDeterminationService service;

    @Test
    @DisplayName("Should return the player with the strongest hand")
    void shouldReturnPlayerWithStrongestHand() {

        Round round = mock(Round.class);

        GamePlayer player1 = mock(GamePlayer.class);
        GamePlayer player2 = mock(GamePlayer.class);

        Card card1 = mock(Card.class);
        Card card2 = mock(Card.class);

        Map<GamePlayer, List<Card>> hands = new LinkedHashMap<>();
        hands.put(player1, List.of(card1));
        hands.put(player2, List.of(card2));

        HandEvaluation evaluation1 = mockEvaluation(card1);
        HandEvaluation evaluation2 = mockEvaluation(card2);

        when(handEvaluatorService.evaluate(anyList()))
                .thenReturn(evaluation1, evaluation2);

        when(handComparator.compare(evaluation2, evaluation1))
                .thenReturn(1);

        List<GamePlayer> winners = service.findWinners(
                round,
                hands,
                List.of(mock(Card.class))
        );

        assertEquals(1, winners.size());
        assertEquals(player2, winners.getFirst());

        verify(handEvaluatorService, times(2)).evaluate(anyList());
        verify(handComparator).compare(evaluation2, evaluation1);
        verify(roundHandEvaluationRepository, times(2))
                .save(any(RoundHandEvaluation.class));
    }

    @Test
    @DisplayName("Should return multiple winners when hands are tied")
    void shouldReturnMultipleWinnersWhenHandsAreTied() {

        Round round = mock(Round.class);

        GamePlayer player1 = mock(GamePlayer.class);
        GamePlayer player2 = mock(GamePlayer.class);

        Card card1 = mock(Card.class);
        Card card2 = mock(Card.class);

        Map<GamePlayer, List<Card>> hands = new LinkedHashMap<>();
        hands.put(player1, List.of(card1));
        hands.put(player2, List.of(card2));

        HandEvaluation evaluation1 = mockEvaluation(card1);
        HandEvaluation evaluation2 = mockEvaluation(card2);

        when(handEvaluatorService.evaluate(anyList()))
                .thenReturn(evaluation1, evaluation2);

        when(handComparator.compare(evaluation2, evaluation1))
                .thenReturn(0);

        List<GamePlayer> winners = service.findWinners(
                round,
                hands,
                List.of()
        );

        assertEquals(2, winners.size());
        assertTrue(winners.containsAll(List.of(player1, player2)));

        verify(handEvaluatorService, times(2)).evaluate(anyList());
        verify(handComparator).compare(evaluation2, evaluation1);
        verify(roundHandEvaluationRepository, times(2))
                .save(any(RoundHandEvaluation.class));
    }

    @Test
    @DisplayName("Should replace the current winner when a stronger hand is found")
    void shouldReplaceCurrentWinnerWhenStrongerHandIsFound() {

        Round round = mock(Round.class);

        GamePlayer player1 = mock(GamePlayer.class);
        GamePlayer player2 = mock(GamePlayer.class);
        GamePlayer player3 = mock(GamePlayer.class);

        Card card1 = mock(Card.class);
        Card card2 = mock(Card.class);
        Card card3 = mock(Card.class);

        Map<GamePlayer, List<Card>> hands = new LinkedHashMap<>();
        hands.put(player1, List.of(card1));
        hands.put(player2, List.of(card2));
        hands.put(player3, List.of(card3));

        HandEvaluation evaluation1 = mockEvaluation(card1);
        HandEvaluation evaluation2 = mockEvaluation(card2);
        HandEvaluation evaluation3 = mockEvaluation(card3);

        when(handEvaluatorService.evaluate(anyList()))
                .thenReturn(evaluation1, evaluation2, evaluation3);

        when(handComparator.compare(any(), any()))
                .thenAnswer(invocation -> {
                    HandEvaluation current = invocation.getArgument(0);
                    HandEvaluation best = invocation.getArgument(1);

                    if (current == evaluation2 && best == evaluation1) {
                        return 1;
                    }

                    return -1;
                });

        List<GamePlayer> winners = service.findWinners(
                round,
                hands,
                List.of()
        );

        assertEquals(1, winners.size());
        assertTrue(winners.contains(player2));

        verify(handEvaluatorService, times(3)).evaluate(anyList());
        verify(handComparator, times(2)).compare(any(), any());
        verify(roundHandEvaluationRepository, times(3))
                .save(any(RoundHandEvaluation.class));
    }

    @Test
    @DisplayName("Should persist each player's hand evaluation")
    void shouldPersistEachPlayersHandEvaluation() {

        Round round = mock(Round.class);
        GamePlayer player = mock(GamePlayer.class);

        Card card = mock(Card.class);
        HandEvaluation evaluation = mockEvaluation(card);

        when(handEvaluatorService.evaluate(anyList()))
                .thenReturn(evaluation);

        ArgumentCaptor<RoundHandEvaluation> captor =
                ArgumentCaptor.forClass(RoundHandEvaluation.class);

        service.findWinners(
                round,
                Map.of(player, List.of(card)),
                List.of()
        );

        verify(roundHandEvaluationRepository).save(captor.capture());

        RoundHandEvaluation persisted = captor.getValue();

        assertEquals(round, persisted.getRound());
        assertEquals(player, persisted.getGamePlayer());
        assertEquals(HandRank.ONE_PAIR, persisted.getHandRank());

        assertEquals(
                List.of(new EvaluatedCard(Rank.ACE, Suit.SPADES)),
                persisted.getBestFiveCards()
        );

        assertEquals(
                List.of(14),
                persisted.getTieBreakValues()
        );
    }

    private HandEvaluation mockEvaluation(Card card) {

        when(card.getRank()).thenReturn(Rank.ACE);
        when(card.getSuit()).thenReturn(Suit.SPADES);

        HandEvaluation evaluation = mock(HandEvaluation.class);

        when(evaluation.bestFiveCards()).thenReturn(List.of(card));
        when(evaluation.rank()).thenReturn(HandRank.ONE_PAIR);
        when(evaluation.tieBreakValues()).thenReturn(List.of(14));

        return evaluation;
    }
}