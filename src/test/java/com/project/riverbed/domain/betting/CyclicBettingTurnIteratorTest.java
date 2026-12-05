package com.project.riverbed.domain.betting;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class CyclicBettingTurnIteratorTest {

    private final UUID p1 = UUID.randomUUID();
    private final UUID p2 = UUID.randomUUID();
    private final UUID p3 = UUID.randomUUID();

    @Test
    @DisplayName("Iterator: Deve avançar ciclicamente respeitando o contrato hasNext/next e reconhecer retorno ao iniciador")
    void shouldIterateCyclicallyAndDetectReturnToStarter() {
        CircularPlayerOrder order = new CircularPlayerOrder(List.of(p1, p2, p3));
        Set<UUID> pending = new HashSet<>(List.of(p1, p2, p3));

        BettingTurnIterator iterator = order.turnIterator(
                p2,
                id -> true,
                pending::contains,
                pending::isEmpty
        );

        assertEquals(p2, iterator.currentPlayerId());
        assertEquals(p2, iterator.getCycleStarterPlayerId());

        // Simula p2 agindo e verifica próximo (p3)
        pending.remove(p2);
        assertTrue(iterator.hasNext());
        assertTrue(iterator.hasNext()); // hasNext deve ser idempotente
        assertEquals(p3, iterator.next());

        // Simula p3 agindo e verifica volta para o início da lista (p1)
        pending.remove(p3);
        assertTrue(iterator.hasNext());
        assertEquals(p1, iterator.next());

        // Simula p1 agindo -> todos agiram e próximo ativo é o iniciador p2
        pending.remove(p1);
        assertFalse(iterator.hasNext());
        assertTrue(iterator.hasReturnedToCycleStarter());
        assertThrows(NoSuchElementException.class, iterator::next);
    }

    @Test
    @DisplayName("Iterator: Deve pular jogadores inativos e suportar atualização do iniciador do ciclo")
    void shouldSkipInactivePlayersAndUpdateCycleStarter() {
        CircularPlayerOrder order = new CircularPlayerOrder(List.of(p1, p2, p3));
        Set<UUID> active = new HashSet<>(List.of(p1, p3));
        Set<UUID> pending = new HashSet<>(List.of(p1, p3));

        BettingTurnIterator iterator = order.turnIterator(
                p1,
                active::contains,
                pending::contains,
                pending::isEmpty
        );

        assertEquals(p1, iterator.currentPlayerId());
        pending.remove(p1);

        // Pula p2 (inativo) e vai para p3
        assertTrue(iterator.hasNext());
        assertEquals(p3, iterator.next());

        // Simula Raise feito por p3 reabrindo p1 e trocando o iniciador para p3
        pending.add(p1);
        pending.remove(p3);
        iterator.setCycleStarter(p3);

        assertTrue(iterator.hasNext());
        assertEquals(p1, iterator.next());

        pending.remove(p1);
        assertFalse(iterator.hasNext());
        assertTrue(iterator.hasReturnedToCycleStarter());
    }
}
