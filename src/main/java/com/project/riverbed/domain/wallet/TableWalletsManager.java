package com.project.riverbed.domain.wallet;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class TableWalletsManager {

    private final WalletFactory walletFactory;
    private final Map<UUID, TableWallets> tables = new ConcurrentHashMap<>();

    public TableWalletsManager(
            @Value("${poker.wallet.initial-chips}") long initialChips
    ) {
        this.walletFactory = new WalletFactory(initialChips);
    }

    public TableWallets initialize(UUID tableId, List<UUID> playerIds) {
        TableWallets existing = tables.get(tableId);

        if (existing != null) {
            return existing;
        }

        TableWallets tableWallets = new TableWallets(tableId, walletFactory);
        tableWallets.initialize(playerIds);

        tables.putIfAbsent(tableId, tableWallets);

        return tableWallets;
    }

    public TableWallets get(UUID tableId) {
        TableWallets wallets = tables.get(tableId);

        if (wallets == null) {
            throw new IllegalStateException(
                    "As carteiras desta mesa não foram inicializadas."
            );
        }

        return wallets;
    }
}