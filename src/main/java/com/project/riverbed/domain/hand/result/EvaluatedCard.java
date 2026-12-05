package com.project.riverbed.domain.hand.result;

import com.project.riverbed.domain.card.enums.Rank;
import com.project.riverbed.domain.card.enums.Suit;

public record EvaluatedCard(
        Rank rank,
        Suit suit
) {
}
