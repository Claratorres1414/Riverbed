package com.project.riverbed.domain.betting.exceptions;

import java.util.UUID;

/**
 * Exceção lançada quando um jogador tenta agir fora da sua vez (CA01).
 */
public class NotPlayersTurnException extends RuntimeException {

    public NotPlayersTurnException(UUID attemptedPlayerId, UUID activePlayerId) {
        super("Não é a vez do jogador " + attemptedPlayerId
                + ". Jogador ativo no momento: " + activePlayerId + ".");
    }
}
