package com.project.riverbed.domain.pot;

import jakarta.persistence.*;
import lombok.*;

import java.util.*;

@Entity
@Table(name = "pots")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Pot {

    @Embeddable
    @Getter
    @NoArgsConstructor(access = AccessLevel.PROTECTED)
    @EqualsAndHashCode
    public static class Contribution {

        @Column(name = "player_id", nullable = false)
        private UUID playerId;

        @Column(nullable = false)
        private long amount;

        public Contribution(UUID playerId, long amount) {
            this.playerId = playerId;
            this.amount = amount;
        }

        public UUID playerId() {
            return playerId;
        }

        public long amount() {
            return amount;
        }
    }

    @Id
    @Column(name = "round_id", nullable = false)
    private UUID roundId;

    @ElementCollection
    @CollectionTable(
            name = "pot_contributions",
            joinColumns = @JoinColumn(name = "round_id")
    )
    @OrderColumn(name = "position")
    private List<Contribution> history = new ArrayList<>();

    @ElementCollection
    @CollectionTable(
            name = "pot_folded_players",
            joinColumns = @JoinColumn(name = "round_id")
    )
    @Column(name = "player_id", nullable = false)
    private Set<UUID> folded = new HashSet<>();

    @Column(nullable = false)
    private long total = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PotStatus status = PotStatus.ABERTO;

    public Pot(UUID roundId) {
        this.roundId = Objects.requireNonNull(
                roundId,
                "A rodada é obrigatória."
        );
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
} //