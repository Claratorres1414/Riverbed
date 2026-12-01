package com.project.riverbed.domain.wallet;

import java.util.UUID;

public class InsufficientFundsException extends RuntimeException {

    public InsufficientFundsException(UUID playerId, long requested, long available) {
        super("Saldo insuficiente do jogador " + playerId
                + ": solicitado " + requested + ", disponível " + available + ".");
    }
}
