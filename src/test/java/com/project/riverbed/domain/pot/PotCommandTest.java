package com.project.riverbed.domain.pot;

import com.project.riverbed.domain.wallet.InsufficientFundsException;
import com.project.riverbed.domain.wallet.TableWallets;
import com.project.riverbed.domain.wallet.WalletFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PotCommandTest {

    private final UUID ana = UUID.randomUUID();
    private final UUID bruno = UUID.randomUUID();
    private final UUID carla = UUID.randomUUID();

    private TableWallets wallets;
    private Pot pot;
    private final PotCommandInvoker invoker = new PotCommandInvoker();

    @BeforeEach
    void setUp() {
        wallets = new TableWallets(UUID.randomUUID(), new WalletFactory(1000));
        wallets.initialize(List.of(ana, bruno, carla));
        pot = new Pot(UUID.randomUUID());
    }

    @Test
    void shouldStartWithZeroAndAccumulateContributions() {
        assertEquals(0, pot.getTotal());

        invoker.execute(List.of(
                new ContributeToPotCommand(pot, wallets, ana, 10),
                new ContributeToPotCommand(pot, wallets, bruno, 25)
        ));

        assertEquals(35, pot.getTotal());
        assertEquals(10, pot.contributionOf(ana));
        assertEquals(990, wallets.balanceOf(ana));
        assertEquals(2, pot.getContributions().size());
    }

    @Test
    void shouldRejectContributionAboveBalanceWithoutChangingPot() {
        ContributeToPotCommand command = new ContributeToPotCommand(pot, wallets, ana, 1001);

        assertThrows(InsufficientFundsException.class, command::execute);
        assertEquals(0, pot.getTotal());
        assertEquals(1000, wallets.balanceOf(ana));
    }

    @Test
    void shouldRejectContributionFromFoldedPlayer() {
        pot.fold(bruno);
        ContributeToPotCommand command = new ContributeToPotCommand(pot, wallets, bruno, 10);

        assertThrows(IllegalStateException.class, command::execute);
        assertEquals(1000, wallets.balanceOf(bruno));
        assertEquals(0, pot.getTotal());
    }

    @Test
    void shouldSplitTieEquallyGivingRemainderToFirstWinners() {
        invoker.execute(List.of(new ContributeToPotCommand(pot, wallets, ana, 10)));
        pot.close();

        invoker.execute(List.of(new DistributePotCommand(pot, wallets, List.of(ana, bruno, carla))));

        assertEquals(PotStatus.DISTRIBUIDO, pot.getStatus());
        assertEquals(990 + 4, wallets.balanceOf(ana));
        assertEquals(1000 + 3, wallets.balanceOf(bruno));
        assertEquals(1000 + 3, wallets.balanceOf(carla));
    }

    @Test
    void shouldNotAllowSecondDistribution() {
        pot.close();
        invoker.execute(List.of(new DistributePotCommand(pot, wallets, List.of(ana))));

        assertThrows(IllegalStateException.class,
                () -> new DistributePotCommand(pot, wallets, List.of(bruno)).execute());
        assertEquals(1000, wallets.balanceOf(bruno));
    }

    @Test
    void shouldRollBackContributionsAndDistributionWhenAnyCommandFails() {
        UUID unknownPlayer = UUID.randomUUID();
        invoker.execute(List.of(
                new ContributeToPotCommand(pot, wallets, ana, 10),
                new ContributeToPotCommand(pot, wallets, bruno, 20)
        ));
        pot.close();

        assertThrows(IllegalArgumentException.class, () -> invoker.execute(List.of(
                new DistributePotCommand(pot, wallets, List.of(ana, unknownPlayer))
        )));

        assertEquals(PotStatus.ENCERRADO, pot.getStatus());
        assertEquals(30, pot.getTotal());
        assertEquals(990, wallets.balanceOf(ana));
    }
}
