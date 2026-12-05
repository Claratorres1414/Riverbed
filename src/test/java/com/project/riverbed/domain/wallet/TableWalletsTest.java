package com.project.riverbed.domain.wallet;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TableWalletsTest {

    private final UUID ana = UUID.randomUUID();
    private final UUID bruno = UUID.randomUUID();

    private TableWallets newTable(long chips) {
        return new TableWallets(UUID.randomUUID(), new WalletFactory(chips));
    }

    @Test
    void shouldCreateOneWalletPerPlayerWithInitialChips() {
        TableWallets table = newTable(1000);
        table.initialize(List.of(ana, bruno));

        assertEquals(1000, table.balanceOf(ana));
        assertEquals(1000, table.balanceOf(bruno));
    }

    @Test
    void shouldNotInitializeTwice() {
        TableWallets table = newTable(1000);
        table.initialize(List.of(ana));

        assertThrows(IllegalStateException.class, () -> table.initialize(List.of(ana, bruno)));
        assertThrows(IllegalArgumentException.class, () -> table.balanceOf(bruno));
        assertEquals(1000, table.balanceOf(ana));
    }

    @Test
    void shouldRejectSamePlayerTwiceInSameTable() {
        TableWallets table = newTable(1000);

        assertThrows(IllegalArgumentException.class, () -> table.initialize(List.of(ana, ana)));
        assertFalse(table.isInitialized());
    }

    @Test
    void shouldCreditAndDebitUpdatingBalance() {
        TableWallets table = newTable(1000);
        table.initialize(List.of(ana));

        table.debit(ana, 300);
        table.credit(ana, 50);

        assertEquals(750, table.balanceOf(ana));
    }

    @Test
    void shouldRejectDebitAboveBalance() {
        TableWallets table = newTable(1000);
        table.initialize(List.of(ana));

        assertThrows(InsufficientFundsException.class, () -> table.debit(ana, 1001));
        assertEquals(1000, table.balanceOf(ana));
    }

    @Test
    void shouldRejectOperationsForNonParticipant() {
        TableWallets table = newTable(1000);
        table.initialize(List.of(ana));

        assertThrows(IllegalArgumentException.class, () -> table.balanceOf(bruno));
        assertThrows(IllegalArgumentException.class, () -> table.debit(bruno, 10));
    }

    @Test
    void shouldKeepIndependentBalancesAcrossTables() {
        TableWallets mesa1 = newTable(1000);
        TableWallets mesa2 = newTable(500);
        mesa1.initialize(List.of(ana));
        mesa2.initialize(List.of(ana));

        mesa1.debit(ana, 300);

        assertEquals(700, mesa1.balanceOf(ana));
        assertEquals(500, mesa2.balanceOf(ana));
    }
}
