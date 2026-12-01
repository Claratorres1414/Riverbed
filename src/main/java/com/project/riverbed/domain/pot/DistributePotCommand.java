package com.project.riverbed.domain.pot;

import com.project.riverbed.domain.wallet.TableWallets;

import java.util.*;

/**
 * Command: encerra a distribuição do pote e credita os vencedores (RF09 a RF13, CA07 a CA10).
 * Em empate, o valor é dividido igualmente; as fichas que sobram (indivisíveis) vão, uma a uma,
 * para os primeiros vencedores da lista.
 */
public final class DistributePotCommand implements PotCommand {

    private final Pot pot;
    private final TableWallets wallets;
    private final List<UUID> winners;
    private final List<UUID> credited = new ArrayList<>();
    private Map<UUID, Long> payouts = Map.of();
    private boolean distributed = false;

    public DistributePotCommand(Pot pot, TableWallets wallets, Collection<? extends UUID> winners) {
        this.pot = Objects.requireNonNull(pot);
        this.wallets = Objects.requireNonNull(wallets);
        if (winners == null || winners.isEmpty()) {
            throw new IllegalArgumentException("É necessário informar ao menos um vencedor.");
        }
        if (new HashSet<>(winners).size() != winners.size()) {
            throw new IllegalArgumentException("Um vencedor não pode aparecer duas vezes.");
        }
        this.winners = List.copyOf(winners);
    }

    @Override
    public void execute() {
        pot.markDistributed();
        distributed = true;

        payouts = split(pot.getTotal(), winners);

        for (UUID winner : winners) {
            long share = payouts.get(winner);
            if (share > 0) {
                wallets.credit(winner, share);
                credited.add(winner);
            }
        }
    }

    @Override
    public void undo() {
        for (UUID winner : credited) {
            wallets.debit(winner, payouts.get(winner));
        }
        credited.clear();

        if (distributed) {
            pot.revertDistribution();
            distributed = false;
        }
    }

    static Map<UUID, Long> split(long total, List<UUID> winners) {
        long base = total / winners.size();
        long remainder = total % winners.size();

        Map<UUID, Long> result = new LinkedHashMap<>();
        for (int i = 0; i < winners.size(); i++) {
            result.put(winners.get(i), base + (i < remainder ? 1 : 0));
        }
        return result;
    }
}
