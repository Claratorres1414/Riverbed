package com.project.riverbed.domain.round.lifecycle.exceptions;

import java.util.UUID;

public class RoundLifecycleNotFoundException extends RuntimeException {

    public RoundLifecycleNotFoundException(UUID roundId) {
        super("Ciclo de vida não encontrado para a rodada " + roundId + ".");
    }
}
