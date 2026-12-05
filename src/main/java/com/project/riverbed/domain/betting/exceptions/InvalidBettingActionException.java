package com.project.riverbed.domain.betting.exceptions;

/**
 * Exceção lançada quando uma ação de aposta é inválida para o estado atual do ciclo.
 */
public class InvalidBettingActionException extends RuntimeException {

    public InvalidBettingActionException(String message) {
        super(message);
    }
}
