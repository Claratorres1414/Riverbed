package com.project.riverbed.domain.round.dtos;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class WinnerResponse {
    private List<WinnerDTO> winners;
}
