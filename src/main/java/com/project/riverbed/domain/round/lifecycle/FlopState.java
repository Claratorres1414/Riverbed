package com.project.riverbed.domain.round.lifecycle;

public final class FlopState implements RoundState {

    @Override
    public RoundPhase phase() {
        return RoundPhase.FLOP;
    }

    @Override
    public int communityCardsToDeal() {
        return 3;
    }

    @Override
    public RoundState next() {
        return new TurnState();
    }
}
