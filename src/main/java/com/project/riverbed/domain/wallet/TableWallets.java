package com.project.riverbed.domain.wallet;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Conjunto de carteiras de uma mesa. Garante uma carteira por jogador (RF07),
 * inicialização única (RF08) e independência entre mesas (RF09), pois cada mesa tem o seu próprio objeto.
 */
public final class TableWallets {

    private final UUID tableId;
    private final WalletFactory walletFactory;
    private final Map<UUID, Wallet> wallets = new LinkedHashMap<>();
    private boolean initialized = false;

    public TableWallets(UUID tableId, WalletFactory walletFactory) {
        this.tableId = Objects.requireNonNull(tableId, "A mesa é obrigatória.");
        this.walletFactory = Objects.requireNonNull(walletFactory, "A fábrica é obrigatória.");
    }

    public void initialize(List<UUID> playerIds) {
        if (initialized) {
            throw new IllegalStateException("As carteiras desta mesa já foram inicializadas.");
        }

        Map<UUID, Wallet> created = new LinkedHashMap<>();
        for (UUID playerId : playerIds) {
            if (created.put(playerId, walletFactory.create(tableId, playerId)) != null) {
                throw new IllegalArgumentException("Um jogador não pode possuir mais de uma carteira na mesa.");
            }
        }

        wallets.putAll(created);
        initialized = true;
    }

    public boolean isInitialized() {
        return initialized;
    }

    public long balanceOf(UUID playerId) {
        return requireWallet(playerId).getBalance();
    }

    public void credit(UUID playerId, long amount) {
        requireWallet(playerId).credit(amount);
    }

    public void debit(UUID playerId, long amount) {
        requireWallet(playerId).debit(amount);
    }

    private Wallet requireWallet(UUID playerId) {
        Wallet wallet = wallets.get(playerId);
        if (wallet == null) {
            throw new IllegalArgumentException("O jogador não participa desta mesa.");
        }
        return wallet;
    }
}
