package com.project.riverbed.domain.pot;

import com.project.riverbed.domain.wallet.InsufficientFundsException;
import com.project.riverbed.domain.wallet.TableWallets;

import java.util.Objects;
import java.util.UUID;

/**
 * Command: debita a carteira do jogador e registra a contribuição no pote (RF04 a RF06, CA06).
 */
public final class ContributeToPotCommand implements PotCommand {

    private final Pot pot;
    private final TableWallets wallets;
    private final UUID playerId;
    private final long amount;
    private Pot.Contribution applied;

    public ContributeToPotCommand(Pot pot, TableWallets wallets, UUID playerId, long amount) {
        this.pot = Objects.requireNonNull(pot);
        this.wallets = Objects.requireNonNull(wallets);
        this.playerId = Objects.requireNonNull(playerId);
        this.amount = amount;
    }

    @Override
    public void execute() {
        long balance = wallets.balanceOf(playerId);
        if (amount > balance) {
            throw new InsufficientFundsException(playerId, amount, balance);
        }
        applied = pot.contribute(playerId, amount);
        wallets.debit(playerId, amount);
    }

    @Override
    public void undo() {
        if (applied == null) {
            return;
        }
        wallets.credit(playerId, amount);
        pot.revert(applied);
        applied = null;
    }
}
