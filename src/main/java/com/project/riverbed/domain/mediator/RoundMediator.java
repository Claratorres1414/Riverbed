package com.project.riverbed.domain.mediator;

import com.project.riverbed.domain.card.entitys.Card;
import com.project.riverbed.domain.round.dtos.WinnerResponse;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface RoundMediator {
    WinnerResponse endRound(UUID roundId, Map<UUID, List<Card>> tempTableCards);
}
