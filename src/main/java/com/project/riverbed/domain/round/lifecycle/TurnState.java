package com.project.riverbed.domain.round.lifecycle;

public final class TurnState implements RoundState {

    @Override
    public RoundPhase phase() {
        return RoundPhase.TURN;
    }

    @Override
    public int communityCardsToDeal() {
        return 1;
    }

    @Override
    public RoundState next() {
        return new RiverState();
    }
}
