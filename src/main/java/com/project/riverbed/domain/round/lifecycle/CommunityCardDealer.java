package com.project.riverbed.domain.round.lifecycle;

import com.project.riverbed.domain.card.entitys.Card;

import java.util.List;
import java.util.UUID;

/**
 * Porta para a distribuição de cartas comunitárias. Desacopla o ciclo de vida da rodada
 * do baralho concreto, permitindo testar as transições sem infraestrutura.
 */
public interface CommunityCardDealer {

    /**
     * Retira exatamente {@code quantity} cartas do baralho da rodada.
     */
    List<Card> deal(UUID roundId, int quantity);
}
