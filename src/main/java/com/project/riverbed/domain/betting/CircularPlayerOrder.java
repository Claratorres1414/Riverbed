package com.project.riverbed.domain.betting;

import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * Aggregate do padrão Iterator: mantém a sequência ordenada dos jogadores da rodada,
 * permite percorrê-la ciclicamente e fabrica instâncias de {@link BettingTurnIterator} (RF03, CA02, CA03).
 */
public final class CircularPlayerOrder implements Iterable<UUID> {

    private final List<UUID> order;
    private final Map<UUID, Integer> indexByPlayer;

    public CircularPlayerOrder(List<UUID> playerOrder) {
        if (playerOrder == null || playerOrder.size() < 2) {
            throw new IllegalArgumentException("São necessários ao menos dois jogadores para o ciclo de apostas.");
        }

        List<UUID> copy = new ArrayList<>(playerOrder.size());
        Map<UUID, Integer> indexMap = new HashMap<>(playerOrder.size());
        for (int i = 0; i < playerOrder.size(); i++) {
            UUID playerId = Objects.requireNonNull(playerOrder.get(i), "O identificador do jogador não pode ser nulo.");
            if (indexMap.put(playerId, i) != null) {
                throw new IllegalArgumentException("Jogador duplicado na ordem de participação: " + playerId);
            }
            copy.add(playerId);
        }

        this.order = List.copyOf(copy);
        this.indexByPlayer = Map.copyOf(indexMap);
    }

    @Override
    public Iterator<UUID> iterator() {
        return order.iterator();
    }

    /**
     * Cria um iterador cíclico de turnos de apostas a partir do jogador inicial informado.
     */
    public BettingTurnIterator turnIterator(
            UUID startingPlayerId,
            Predicate<UUID> activePredicate,
            Predicate<UUID> pendingPredicate,
            BooleanSupplier shouldStopSupplier
    ) {
        return new CyclicBettingTurnIterator(
                this,
                startingPlayerId,
                activePredicate,
                pendingPredicate,
                shouldStopSupplier
        );
    }

    public boolean contains(UUID playerId) {
        return playerId != null && indexByPlayer.containsKey(playerId);
    }

    public int size() {
        return order.size();
    }

    public List<UUID> asList() {
        return order;
    }

    /**
     * Retorna o primeiro jogador elegível a partir da posição inicial (inclusive), percorrendo ciclicamente.
     */
    public Optional<UUID> firstEligibleFrom(UUID startingPlayerId, Predicate<UUID> eligible) {
        Integer startIdx = indexByPlayer.get(startingPlayerId);
        if (startIdx == null) {
            throw new IllegalArgumentException("O jogador inicial não pertence à sequência da rodada: " + startingPlayerId);
        }

        for (int offset = 0; offset < order.size(); offset++) {
            UUID candidate = order.get((startIdx + offset) % order.size());
            if (eligible.test(candidate)) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    /**
     * Retorna o próximo jogador elegível após o jogador atual, dando a volta na sequência após o último (CA03).
     */
    public Optional<UUID> nextAfter(UUID currentPlayerId, Predicate<UUID> eligible) {
        Integer currentIdx = indexByPlayer.get(currentPlayerId);
        if (currentIdx == null) {
            throw new IllegalArgumentException("O jogador não pertence à sequência da rodada: " + currentPlayerId);
        }

        for (int offset = 1; offset <= order.size(); offset++) {
            UUID candidate = order.get((currentIdx + offset) % order.size());
            if (eligible.test(candidate)) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }
}
