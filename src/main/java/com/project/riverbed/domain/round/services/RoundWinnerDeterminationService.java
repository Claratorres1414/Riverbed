package com.project.riverbed.domain.round.services;

import com.project.riverbed.domain.card.entitys.Card;
import com.project.riverbed.domain.game.GamePlayer;
import com.project.riverbed.domain.hand.result.HandEvaluation;
import com.project.riverbed.domain.hand.service.HandComparator;
import com.project.riverbed.domain.hand.service.HandEvaluatorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RoundWinnerDeterminationService {

    private final HandEvaluatorService handEvaluatorService;
    private final HandComparator handComparator;

    public List<GamePlayer> findWinners(
            Map<GamePlayer, List<Card>> hands,
            List<Card> communityCards
    ) {
        List<GamePlayer> winners = new ArrayList<>();

        Map<GamePlayer, HandEvaluation> evaluations = new LinkedHashMap<>();

        for (Map.Entry<GamePlayer, List<Card>> entry : hands.entrySet()) {
            List<Card> completeHand = new ArrayList<>(entry.getValue());
            completeHand.addAll(communityCards);

            HandEvaluation evaluation =
                    handEvaluatorService.evaluate(completeHand);

            evaluations.put(entry.getKey(), evaluation);
        }

        HandEvaluation bestEvaluation = null;

        for (Map.Entry<GamePlayer, HandEvaluation> entry : evaluations.entrySet()) {
            GamePlayer player = entry.getKey();
            HandEvaluation evaluation = entry.getValue();

            if (bestEvaluation == null) {
                bestEvaluation = evaluation;
                winners.add(player);
                continue;
            }

            int comparison = handComparator.compare(
                    evaluation,
                    bestEvaluation
            );

            if (comparison > 0) {
                bestEvaluation = evaluation;
                winners.clear();
                winners.add(player);
            } else if (comparison == 0) {
                winners.add(player);
            }
        }

        return winners;
    }
}