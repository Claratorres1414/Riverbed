package com.project.riverbed.domain.mediator;

import com.project.riverbed.domain.round.dtos.WinnerResponse;
import com.project.riverbed.domain.round.lifecycle.RoundLifecycleSnapshot;

import java.util.UUID;

public interface RoundMediator {
    WinnerResponse endRound(UUID roundId, RoundLifecycleSnapshot lifecycle);
}
