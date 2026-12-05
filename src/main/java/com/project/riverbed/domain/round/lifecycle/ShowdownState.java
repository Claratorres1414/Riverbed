package com.project.riverbed.domain.round.lifecycle;

import com.project.riverbed.domain.round.lifecycle.exceptions.InvalidRoundStateException;

/**
 * Estado terminal: verificação do vencedor (RF07, RF13). É aqui que será plugada a
 * avaliação de mãos; nenhuma carta é distribuída e não há fase seguinte.
 */
public final class ShowdownState implements RoundState {

    @Override
    public RoundPhase phase() {
        return RoundPhase.SHOWDOWN;
    }

    @Override
    public int communityCardsToDeal() {
        return 0;
    }

    @Override
    public RoundState next() {
        throw new InvalidRoundStateException(
                "A rodada já está na verificação do vencedor; não há próxima fase."
        );
    }
}
