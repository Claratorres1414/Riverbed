package com.project.riverbed.domain.pot;

import java.util.*;

/**
 * Pote de uma rodada: acumula contribuições, guarda o histórico e controla o estado (ABERTO, ENCERRADO, DISTRIBUIDO).
 * Operações que movimentam fichas devem ser feitas por meio de PotCommand.
 */
public final class Pot {

    public record Contribution(UUID playerId, long amount) {
    }

    private final UUID roundId;
    private final List<Contribution> history = new ArrayList<>();
    private final Set<UUID> folded = new HashSet<>();
    private long total = 0;
    private PotStatus status = PotStatus.ABERTO;

    public Pot(UUID roundId) {
        this.roundId = Objects.requireNonNull(roundId, "A rodada é obrigatória.");
    }

    Contribution contribute(UUID playerId, long amount) {
        if (status != PotStatus.ABERTO) {
            throw new IllegalStateException("O pote não aceita novas contribuições.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("A contribuição deve ser maior que zero.");
        }
        if (folded.contains(playerId)) {
            throw new IllegalStateException("Jogador que desistiu não pode contribuir para o pote.");
        }

        Contribution contribution = new Contribution(playerId, amount);
        history.add(contribution);
        total += amount;
        return contribution;
    }

    void revert(Contribution contribution) {
        int index = history.lastIndexOf(contribution);
        if (index < 0) {
            throw new IllegalStateException("Contribuição inexistente no histórico do pote.");
        }
        history.remove(index);
        total -= contribution.amount();
    }

    public void fold(UUID playerId) {
        folded.add(Objects.requireNonNull(playerId));
    }

    public void close() {
        if (status != PotStatus.ABERTO) {
            throw new IllegalStateException("Somente um pote aberto pode ser encerrado.");
        }
        status = PotStatus.ENCERRADO;
    }

    void markDistributed() {
        if (status == PotStatus.DISTRIBUIDO) {
            throw new IllegalStateException("O pote já foi distribuído.");
        }
        if (status != PotStatus.ENCERRADO) {
            throw new IllegalStateException("O pote precisa estar encerrado antes da distribuição.");
        }
        status = PotStatus.DISTRIBUIDO;
    }

    void revertDistribution() {
        if (status != PotStatus.DISTRIBUIDO) {
            throw new IllegalStateException("O pote não está distribuído.");
        }
        status = PotStatus.ENCERRADO;
    }

    public UUID getRoundId() {
        return roundId;
    }

    public long getTotal() {
        return total;
    }

    public PotStatus getStatus() {
        return status;
    }

    public long contributionOf(UUID playerId) {
        return history.stream()
                .filter(c -> c.playerId().equals(playerId))
                .mapToLong(Contribution::amount)
                .sum();
    }

    public List<Contribution> getContributions() {
        return List.copyOf(history);
    }
}
