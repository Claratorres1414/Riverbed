package com.project.riverbed.domain.round.dtos;

import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class WinnerDTO {

    private UUID playerId;
    private String username;
}