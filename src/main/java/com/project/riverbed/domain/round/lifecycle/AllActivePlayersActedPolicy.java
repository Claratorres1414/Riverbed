package com.project.riverbed.domain.round.lifecycle;

import org.springframework.stereotype.Component;


@Component
public class AllActivePlayersActedPolicy implements StageCompletionPolicy {

    @Override
    public boolean isStageComplete(RoundLifecycle lifecycle) {
        return lifecycle.getPendingPlayers().isEmpty();
    }
}
