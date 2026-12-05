package com.project.riverbed.domain.round.dtos;

import com.project.riverbed.domain.betting.BettingActionType;

/** Dados necessários para executar uma ação de apostas na rodada. */
public record BettingActionRequest(
        BettingActionType actionType,
        long amount
) {
}
