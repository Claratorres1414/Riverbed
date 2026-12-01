package com.project.riverbed.domain.game.dtos;

import com.project.riverbed.domain.game.GameStatus;

import java.util.UUID;

public record GameDetailResponse(
        UUID id,
        GameStatus status,
        Integer maxPlayers,
        UUID creatorId
) {
}
