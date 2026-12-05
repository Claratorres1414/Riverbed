package com.project.riverbed.domain.betting;

import java.util.Iterator;
import java.util.UUID;

/**
 * Padrão Comportamental Iterator: define a interface de iteração cíclica sobre
 * os jogadores elegíveis de uma etapa de apostas, mantendo a referência ao
 * jogador iniciador do ciclo para evitar iterações infinitas e identificar o encerramento.
 */
public interface BettingTurnIterator extends Iterator<UUID> {

    /**
     * Retorna o jogador atualmente posicionado pelo iterador.
     */
    UUID currentPlayerId();

    /**
     * Retorna a referência ao jogador que iniciou o ciclo de apostas atual.
     */
    UUID getCycleStarterPlayerId();

    /**
     * Atualiza a referência ao jogador iniciador do ciclo (ex.: após Raise ou saída do iniciador).
     */
    void setCycleStarter(UUID starterPlayerId);

    /**
     * Indica se o próximo passo cíclico após o jogador atual retornou ao iniciador do ciclo.
     */
    boolean hasReturnedToCycleStarter();
}
