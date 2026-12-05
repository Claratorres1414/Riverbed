package com.project.riverbed.domain.round.lifecycle;

import com.project.riverbed.domain.card.entitys.Card;
import com.project.riverbed.domain.card.facade.CardDeckFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;


@Component
@RequiredArgsConstructor
public class DeckCommunityCardDealer implements CommunityCardDealer {

    private final CardDeckFacade cardDeckFacade;

    @Override
    public List<Card> deal(UUID roundId, int quantity) {
        return cardDeckFacade.dealCommunityCards(roundId, quantity);
    }
}
