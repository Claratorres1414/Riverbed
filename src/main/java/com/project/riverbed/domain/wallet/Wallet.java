package com.project.riverbed.domain.wallet;

import java.util.Objects;
import java.util.UUID;

/**
 * Carteira de fichas de um jogador em uma mesa.
 * O construtor é de pacote: carteiras só são criadas pelo WalletFactory.
 */
public final class Wallet {

    private final UUID tableId;
    private final UUID playerId;
    private long balance;

    Wallet(UUID tableId, UUID playerId, long initialBalance) {
        this.tableId = Objects.requireNonNull(tableId, "A mesa é obrigatória.");
        this.playerId = Objects.requireNonNull(playerId, "O jogador é obrigatório.");
        if (initialBalance < 0) {
            throw new IllegalArgumentException("O saldo inicial não pode ser negativo.");
        }
        this.balance = initialBalance;
    }

    public void credit(long amount) {
        requirePositive(amount);
        balance += amount;
    }

    public void debit(long amount) {
        requirePositive(amount);
        if (amount > balance) {
            throw new InsufficientFundsException(playerId, amount, balance);
        }
        balance -= amount;
    }

    public UUID getTableId() {
        return tableId;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public long getBalance() {
        return balance;
    }

    private static void requirePositive(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("O valor deve ser maior que zero.");
        }
    }
}
