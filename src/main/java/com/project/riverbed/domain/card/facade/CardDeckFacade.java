package com.project.riverbed.domain.card.facade;

import com.project.riverbed.domain.card.entitys.Card;
import com.project.riverbed.domain.card.repositorys.CardRepository;
import com.project.riverbed.domain.deck.entitys.Deck;
import com.project.riverbed.domain.deck.services.CardDistributionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CardDeckFacade {

    private final CardRepository cardRepository;
    private final CardDistributionService cardDistributionService;

    public List<Card> getAvailableCards() {
        return cardRepository.findAll();
    }

    public Deck createDeck() {
        return new Deck(cardRepository.findAll());
    }

    public Map<UUID, List<Card>> distributeCards(
            UUID roundId,
            List<UUID> playerIds
    ) {
        return cardDistributionService.distribute(roundId, playerIds);
    }

    public List<Card> distributeCommunityCards(UUID roundId) {
        return cardDistributionService
                .tempDistributeAllCommunityCards(roundId);
    }

    public void removeDeck(UUID roundId) {
        cardDistributionService.removeDeck(roundId);
    }
}
