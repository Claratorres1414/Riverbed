package com.project.riverbed.domain.round.lifecycle;


public interface RoundState {

    RoundPhase phase();

 
    int communityCardsToDeal();


    RoundState next();

    default boolean acceptsPlayerActions() {
        return phase().isBettingPhase();
    }

    default void enter(RoundLifecycle context) {
        int quantity = communityCardsToDeal();
        if (quantity > 0) {
            context.dealCommunityCards(quantity);
        }
    }
}
