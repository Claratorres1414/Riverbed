package com.project.riverbed.domain.betting;

import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * ConcreteIterator do padrão Iterator: percorre ciclicamente a sequência de jogadores
 * da rodada, ignorando jogadores inelegíveis (Fold/All-in) ou sem ação pendente,
 * e interrompendo a iteração quando as condições de encerramento da etapa são satisfeitas.
 */
public final class CyclicBettingTurnIterator implements BettingTurnIterator {

    private final CircularPlayerOrder playerOrder;
    private final Predicate<UUID> activePredicate;
    private final Predicate<UUID> pendingPredicate;
    private final BooleanSupplier shouldStopSupplier;

    private UUID currentPlayerId;
    private UUID cycleStarterPlayerId;

    CyclicBettingTurnIterator(
            CircularPlayerOrder playerOrder,
            UUID startingPlayerId,
            Predicate<UUID> activePredicate,
            Predicate<UUID> pendingPredicate,
            BooleanSupplier shouldStopSupplier
    ) {
        this.playerOrder = Objects.requireNonNull(playerOrder, "A ordem dos jogadores é obrigatória.");
        this.activePredicate = Objects.requireNonNull(activePredicate, "O predicado de jogadores ativos é obrigatório.");
        this.pendingPredicate = Objects.requireNonNull(pendingPredicate, "O predicado de ações pendentes é obrigatório.");
        this.shouldStopSupplier = Objects.requireNonNull(shouldStopSupplier, "A condição de parada é obrigatória.");

        UUID initialStarter = this.playerOrder.firstEligibleFrom(startingPlayerId, activePredicate)
                .orElseThrow(() -> new IllegalStateException("Nenhum jogador ativo elegível encontrado."));

        this.currentPlayerId = initialStarter;
        this.cycleStarterPlayerId = initialStarter;
    }

    @Override
    public boolean hasNext() {
        if (shouldStopSupplier.getAsBoolean()) {
            return false;
        }
        return findNextPendingActive().isPresent();
    }

    @Override
    public UUID next() {
        if (shouldStopSupplier.getAsBoolean()) {
            throw new NoSuchElementException("O ciclo de apostas já atingiu a condição de encerramento.");
        }
        UUID nextPlayer = findNextPendingActive()
                .orElseThrow(() -> new NoSuchElementException("Não há mais jogadores pendentes neste ciclo de apostas."));
        this.currentPlayerId = nextPlayer;
        return nextPlayer;
    }

    @Override
    public UUID currentPlayerId() {
        return currentPlayerId;
    }

    @Override
    public UUID getCycleStarterPlayerId() {
        return cycleStarterPlayerId;
    }

    @Override
    public void setCycleStarter(UUID starterPlayerId) {
        this.cycleStarterPlayerId = starterPlayerId;
    }

    @Override
    public boolean hasReturnedToCycleStarter() {
        if (cycleStarterPlayerId == null) {
            return false;
        }
        Optional<UUID> nextActive = playerOrder.nextAfter(currentPlayerId, activePredicate);
        return nextActive.isPresent() && nextActive.get().equals(cycleStarterPlayerId);
    }

    private Optional<UUID> findNextPendingActive() {
        return playerOrder.nextAfter(
                currentPlayerId,
                id -> activePredicate.test(id) && pendingPredicate.test(id)
        );
    }
}
