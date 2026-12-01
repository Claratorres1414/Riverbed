package com.project.riverbed.domain.wallet;

import java.util.UUID;

/**
 * Factory: centraliza a criação de carteiras com a quantidade inicial de fichas da mesa (RF01, RF02).
 */
public final class WalletFactory {

    private final long initialChips;

    public WalletFactory(long initialChips) {
        if (initialChips <= 0) {
            throw new IllegalArgumentException("A quantidade inicial de fichas deve ser maior que zero.");
        }
        this.initialChips = initialChips;
    }

    public Wallet create(UUID tableId, UUID playerId) {
        return new Wallet(tableId, playerId, initialChips);
    }
}
