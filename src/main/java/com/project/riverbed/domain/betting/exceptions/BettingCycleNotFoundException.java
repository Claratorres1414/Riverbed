package com.project.riverbed.domain.betting.exceptions;

import java.util.UUID;

/**
 * Exceção lançada quando não há ciclo de apostas registrado para a rodada informada.
 */
public class BettingCycleNotFoundException extends RuntimeException {

    public BettingCycleNotFoundException(UUID roundId) {
        super("Ciclo de apostas não encontrado para a rodada " + roundId + ".");
    }
}
