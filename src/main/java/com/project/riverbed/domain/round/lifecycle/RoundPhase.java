package com.project.riverbed.domain.round.lifecycle;


public enum RoundPhase {
    PRE_FLOP(0),
    FLOP(3),
    TURN(4),
    RIVER(5),
    SHOWDOWN(5);

    private final int communityCardsOnTable;

    RoundPhase(int communityCardsOnTable) {
        this.communityCardsOnTable = communityCardsOnTable;
    }


    public int communityCardsOnTable() {
        return communityCardsOnTable;
    }

    public boolean isBettingPhase() {
        return this != SHOWDOWN;
    }
}
