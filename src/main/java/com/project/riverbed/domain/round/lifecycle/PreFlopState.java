package com.project.riverbed.domain.round.lifecycle;

public final class PreFlopState implements RoundState {

    @Override
    public RoundPhase phase() {
        return RoundPhase.PRE_FLOP;
    }

    @Override
    public int communityCardsToDeal() {
        return 0;
    }

    @Override
    public RoundState next() {
        return new FlopState();
    }
}
