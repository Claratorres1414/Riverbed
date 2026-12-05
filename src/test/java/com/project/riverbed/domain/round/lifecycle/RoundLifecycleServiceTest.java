package com.project.riverbed.domain.round.lifecycle;

import com.project.riverbed.domain.card.entitys.Card;
import com.project.riverbed.domain.card.enums.Rank;
import com.project.riverbed.domain.card.enums.Suit;
import com.project.riverbed.domain.round.lifecycle.exceptions.InvalidRoundStateException;
import com.project.riverbed.domain.round.lifecycle.exceptions.RoundLifecycleNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RoundLifecycleServiceTest {

    private final UUID roundId = UUID.randomUUID();
    private final UUID p1 = UUID.randomUUID();
    private final UUID p2 = UUID.randomUUID();

    private RoundLifecycleService service;

    @BeforeEach
    void setUp() {
        List<Card> deck = new ArrayList<>();
        for (Suit suit : Suit.values()) {
            for (Rank rank : Rank.values()) {
                deck.add(Card.builder().suit(suit).rank(rank).build());
            }
        }
        CommunityCardDealer dealer = (id, quantity) -> {
            List<Card> dealt = new ArrayList<>();
            for (int i = 0; i < quantity; i++) {
                dealt.add(deck.removeLast());
            }
            return dealt;
        };
        service = new RoundLifecycleService(dealer, new AllActivePlayersActedPolicy());
    }

    @Test
    void shouldStartLifecycleInPreFlop() {
        RoundLifecycleSnapshot snapshot = service.start(roundId, List.of(p1, p2));

        assertEquals(RoundPhase.PRE_FLOP, snapshot.phase());
        assertEquals(List.of(p1, p2), snapshot.activePlayers());
    }

    @Test
    void shouldNotStartTheSameRoundTwice() {
        service.start(roundId, List.of(p1, p2));

        assertThrows(InvalidRoundStateException.class,
                () -> service.start(roundId, List.of(p1, p2)));
    }

    @Test
    void shouldProgressThroughPlayerActions() {
        service.start(roundId, List.of(p1, p2));

        service.playerActed(roundId, p1);
        RoundLifecycleSnapshot snapshot = service.playerActed(roundId, p2);

        assertEquals(RoundPhase.FLOP, snapshot.phase());
        assertEquals(3, snapshot.communityCards().size());
    }

    @Test
    void shouldRegisterFold() {
        service.start(roundId, List.of(p1, p2));

        RoundLifecycleSnapshot snapshot = service.playerFolded(roundId, p1);

        assertEquals(List.of(p1), snapshot.foldedPlayers());
        assertEquals(RoundPhase.SHOWDOWN, snapshot.phase());
    }

    @Test
    void shouldThrowWhenLifecycleDoesNotExist() {
        UUID unknown = UUID.randomUUID();

        assertThrows(RoundLifecycleNotFoundException.class, () -> service.getState(unknown));
        assertThrows(RoundLifecycleNotFoundException.class, () -> service.playerActed(unknown, p1));
        assertThrows(RoundLifecycleNotFoundException.class, () -> service.playerFolded(unknown, p1));
    }

    @Test
    void shouldForgetLifecycleAfterRemoval() {
        service.start(roundId, List.of(p1, p2));

        service.remove(roundId);

        assertThrows(RoundLifecycleNotFoundException.class, () -> service.getState(roundId));
    }
}
