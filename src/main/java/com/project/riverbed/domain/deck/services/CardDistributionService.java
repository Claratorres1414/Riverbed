
package com.project.riverbed.domain.deck.services;

import com.project.riverbed.domain.card.entitys.Card;
import com.project.riverbed.domain.card.repositorys.CardRepository;
import com.project.riverbed.domain.deck.entitys.Deck;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class CardDistributionService {

    private static final int CARDS_PER_PLAYER = 2;
    private static final int CARDS_PER_TABLE = 5;

    private final CardRepository cardRepository;

    private final Map<UUID, Deck> decks = new ConcurrentHashMap<>();

    public Map<UUID, List<Card>> distribute(
            UUID roundId,
            List<UUID> playerIds
    ) {
        Deck deck = new Deck(cardRepository.findAll());

        Map<UUID, List<Card>> distribution = new HashMap<>();

        for (UUID playerId : playerIds) {
            if (playerId == null) {
                continue;
            }

            distribution.put(playerId, deck.draw(CARDS_PER_PLAYER));
        }

        decks.put(roundId, deck);

        return Map.copyOf(distribution);
    }

    public List<Card> tempDistributeAllCommunityCards(UUID roundId) {
        Deck deck = decks.get(roundId);

        if (deck == null) {
            throw new IllegalStateException(
                    "Não existe baralho associado a esta rodada."
            );
        }

        return new ArrayList<>(deck.draw(CARDS_PER_TABLE));
    }

    public void removeDeck(UUID roundId) {
        decks.remove(roundId);
    }
}
