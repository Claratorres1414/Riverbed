package com.project.riverbed.domain.round;

import com.project.riverbed.domain.card.entitys.Card;
import com.project.riverbed.domain.game.GamePlayer;
import com.project.riverbed.domain.hand.result.HandEvaluation;
import com.project.riverbed.domain.hand.service.HandComparator;
import com.project.riverbed.domain.hand.service.HandEvaluatorService;
import com.project.riverbed.domain.round.services.RoundWinnerDeterminationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
    @InjectMocks
    private RoundWinnerDeterminationService service;

    @Test
    @DisplayName("Should return the player with the strongest hand")
    void shouldReturnPlayerWithStrongestHand() {

        GamePlayer player1 = mock(GamePlayer.class);
        GamePlayer player2 = mock(GamePlayer.class);
        Card card1 = mock(Card.class);
        Card card2 = mock(Card.class);
        Map<GamePlayer, List<Card>> hands = new LinkedHashMap<>();
        hands.put(player1, List.of(card1));
        hands.put(player2, List.of(card2));
        List<Card> communityCards = List.of(mock(Card.class));
        HandEvaluation evaluation1 = mock(HandEvaluation.class);
        HandEvaluation evaluation2 = mock(HandEvaluation.class);
        when(handEvaluatorService.evaluate(anyList()))
                .thenReturn(evaluation1, evaluation2);
        when(handComparator.compare(evaluation2, evaluation1))
                .thenReturn(1);

        List<GamePlayer> winners = service.findWinners(
                hands,
                communityCards
        );

        assertEquals(1, winners.size());
        assertEquals(player2, winners.getFirst());
        verify(handEvaluatorService, times(2)).evaluate(anyList());
        verify(handComparator).compare(evaluation2, evaluation1);
    }

    @Test
    @DisplayName("Should return multiple winners when hands are tied")
    void shouldReturnMultipleWinnersWhenHandsAreTied() {

        GamePlayer player1 = mock(GamePlayer.class);
        GamePlayer player2 = mock(GamePlayer.class);
        Map<GamePlayer, List<Card>> hands = new LinkedHashMap<>();
        hands.put(player1, List.of(mock(Card.class)));
        hands.put(player2, List.of(mock(Card.class)));
        HandEvaluation evaluation1 = mock(HandEvaluation.class);
        HandEvaluation evaluation2 = mock(HandEvaluation.class);
        when(handEvaluatorService.evaluate(anyList()))
                .thenReturn(evaluation1, evaluation2);
        when(handComparator.compare(evaluation2, evaluation1))
                .thenReturn(0);

        List<GamePlayer> winners = service.findWinners(
                hands,
                List.of()
        );

        assertEquals(2, winners.size());
        assertTrue(winners.containsAll(List.of(player1, player2)));
        verify(handEvaluatorService, times(2)).evaluate(anyList());
        verify(handComparator).compare(evaluation2, evaluation1);
    }

    @Test
    @DisplayName("Should replace the current winner when a stronger hand is found")
    void shouldReplaceCurrentWinnerWhenStrongerHandIsFound() {

        GamePlayer player1 = mock(GamePlayer.class);
        GamePlayer player2 = mock(GamePlayer.class);
        GamePlayer player3 = mock(GamePlayer.class);
        Map<GamePlayer, List<Card>> hands = new LinkedHashMap<>();
        hands.put(player1, List.of(mock(Card.class)));
        hands.put(player2, List.of(mock(Card.class)));
        hands.put(player3, List.of(mock(Card.class)));
        HandEvaluation evaluation1 = mock(HandEvaluation.class);
        HandEvaluation evaluation2 = mock(HandEvaluation.class);
        HandEvaluation evaluation3 = mock(HandEvaluation.class);
        when(handEvaluatorService.evaluate(anyList()))
                .thenReturn(evaluation1, evaluation2, evaluation3);
        when(handComparator.compare(any(), any()))
                .thenAnswer(invocation -> {
                    HandEvaluation current = invocation.getArgument(0);
                    HandEvaluation best = invocation.getArgument(1);
                    if (current == evaluation1 || current == evaluation2
                            || current == evaluation3) {
                        if (best == evaluation1) {
                            return current == evaluation2 ? 1 : -1;
                        }
                        if (best == evaluation2) {
                            return current == evaluation3 ? -1 : -1;
                        }
                    }
                    return 0;
                });

        List<GamePlayer> winners = service.findWinners(hands, List.of());

        assertEquals(1, winners.size());
        assertTrue(winners.contains(player2));
        verify(handEvaluatorService, times(3)).evaluate(anyList());
        verify(handComparator, times(2)).compare(any(), any());
    }
}