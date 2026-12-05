package com.project.riverbed.domain.betting;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Posições da rodada calculadas a partir dos assentos fixos da mesa. */
public record PokerPositions(
        UUID dealerId,
        UUID smallBlindId,
        UUID bigBlindId,
        UUID preFlopFirstPlayerId,
        UUID postFlopFirstPlayerId
) {
    public PokerPositions {
        Objects.requireNonNull(dealerId);
        Objects.requireNonNull(smallBlindId);
        Objects.requireNonNull(bigBlindId);
        Objects.requireNonNull(preFlopFirstPlayerId);
        Objects.requireNonNull(postFlopFirstPlayerId);
    }

    /** A ordem deve estar em sentido horário, começando pelo menor seat_number. */
    public static PokerPositions calculate(List<Seat> seats, int dealerSeat) {
        if (seats == null || seats.size() < 2) {
            throw new IllegalArgumentException("São necessários ao menos dois jogadores.");
        }
        List<Seat> ordered = seats.stream()
                .sorted(java.util.Comparator.comparingInt(Seat::seatNumber))
                .toList();
        int dealerIndex = -1;
        for (int i = 0; i < ordered.size(); i++) {
            if (ordered.get(i).seatNumber() == dealerSeat) { dealerIndex = i; break; }
        }
        if (dealerIndex < 0) {
            throw new IllegalArgumentException("O assento do Dealer não pertence à mesa.");
        }
        int smallIndex = (dealerIndex + 1) % ordered.size();
        int bigIndex = (dealerIndex + 2) % ordered.size();
        // Heads-up: Dealer é Small Blind e age primeiro no pré-flop.
        if (ordered.size() == 2) {
            smallIndex = dealerIndex;
            bigIndex = (dealerIndex + 1) % ordered.size();
        }
        int preFlopIndex = ordered.size() == 2 ? dealerIndex : (bigIndex + 1) % ordered.size();
        int postFlopIndex = (dealerIndex + 1) % ordered.size();
        return new PokerPositions(
                ordered.get(dealerIndex).playerId(),
                ordered.get(smallIndex).playerId(),
                ordered.get(bigIndex).playerId(),
                ordered.get(preFlopIndex).playerId(),
                ordered.get(postFlopIndex).playerId()
        );
    }

    public record Seat(int seatNumber, UUID playerId) {
        public Seat { Objects.requireNonNull(playerId); }
    }
}
