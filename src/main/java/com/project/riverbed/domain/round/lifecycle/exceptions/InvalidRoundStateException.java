package com.project.riverbed.domain.round.lifecycle.exceptions;

/**
 * Lançada quando uma operação não é válida para a fase atual da rodada
 * (transição inválida, ação fora de etapa de apostas, carta comunitária em excesso etc.).
 */
public class InvalidRoundStateException extends RuntimeException {

    public InvalidRoundStateException(String message) {
        super(message);
    }
}
