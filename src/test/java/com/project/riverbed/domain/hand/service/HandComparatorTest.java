package com.project.riverbed.domain.hand.service;

import com.project.riverbed.domain.hand.enums.HandRank;
import com.project.riverbed.domain.hand.result.HandEvaluation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
class HandComparatorTest {

    private final HandComparator comparator = new HandComparator();

    @Test
    void shouldReturnPositiveWhenFirstHandHasHigherRank() {
        HandEvaluation first = createEvaluation(
                HandRank.FLUSH,
                List.of(10, 8, 6, 4, 2)
        );

        HandEvaluation second = createEvaluation(
                HandRank.STRAIGHT,
                List.of(14, 13, 12, 11, 10)
        );

        assertTrue(comparator.compare(first, second) > 0);
    }

    @Test
    void shouldReturnNegativeWhenSecondHandHasHigherRank() {
        HandEvaluation first = createEvaluation(
                HandRank.ONE_PAIR,
                List.of(14, 13, 12, 11)
        );

        HandEvaluation second = createEvaluation(
                HandRank.TWO_PAIR,
                List.of(10, 8, 14)
        );

        assertTrue(comparator.compare(first, second) < 0);
    }

    @Test
    void shouldCompareFirstTieBreakValueWhenRanksAreEqual() {
        HandEvaluation first = createEvaluation(
                HandRank.ONE_PAIR,
                List.of(14, 13, 12, 11)
        );

        HandEvaluation second = createEvaluation(
                HandRank.ONE_PAIR,
                List.of(13, 14, 12, 11)
        );

        assertTrue(comparator.compare(first, second) > 0);
    }

    @Test
    void shouldCompareSecondTieBreakValueWhenFirstValuesAreEqual() {
        HandEvaluation first = createEvaluation(
                HandRank.ONE_PAIR,
                List.of(14, 13, 12, 11)
        );

        HandEvaluation second = createEvaluation(
                HandRank.ONE_PAIR,
                List.of(14, 12, 13, 11)
        );

        assertTrue(comparator.compare(first, second) > 0);
    }

    @Test
    void shouldCompareLaterTieBreakValuesWhenPreviousValuesAreEqual() {
        HandEvaluation first = createEvaluation(
                HandRank.HIGH_CARD,
                List.of(14, 13, 12, 10, 8)
        );

        HandEvaluation second = createEvaluation(
                HandRank.HIGH_CARD,
                List.of(14, 13, 12, 10, 7)
        );

        assertTrue(comparator.compare(first, second) > 0);
    }

    @Test
    void shouldReturnZeroWhenHandsAreEqual() {
        HandEvaluation first = createEvaluation(
                HandRank.HIGH_CARD,
                List.of(14, 13, 12, 10, 8)
        );

        HandEvaluation second = createEvaluation(
                HandRank.HIGH_CARD,
                List.of(14, 13, 12, 10, 8)
        );

        assertEquals(0, comparator.compare(first, second));
    }

    @Test
    void shouldBeSymmetricWhenComparingHands() {
        HandEvaluation first = createEvaluation(
                HandRank.TWO_PAIR,
                List.of(14, 13, 12)
        );

        HandEvaluation second = createEvaluation(
                HandRank.TWO_PAIR,
                List.of(14, 13, 11)
        );

        int firstComparison = comparator.compare(first, second);
        int secondComparison = comparator.compare(second, first);

        assertEquals(
                -firstComparison,
                secondComparison
        );
    }

    private HandEvaluation createEvaluation(
            HandRank rank,
            List<Integer> tieBreakValues
    ) {
        return new HandEvaluation(
                rank,
                tieBreakValues,
                List.of()
        );
    }
}