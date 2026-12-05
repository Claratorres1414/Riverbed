package com.project.riverbed.domain.round.lifecycle;

public final class RiverState implements RoundState {

    @Override
    public RoundPhase phase() {
        return RoundPhase.RIVER;
    }

    @Override
    public int communityCardsToDeal() {
        return 1;
    }

    @Override
    public RoundState next() {
        return new ShowdownState();
    }
}
