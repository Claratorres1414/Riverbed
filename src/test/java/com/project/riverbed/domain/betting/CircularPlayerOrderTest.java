package com.project.riverbed.domain.betting;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CircularPlayerOrderTest {

    private final UUID p1 = UUID.randomUUID();
    private final UUID p2 = UUID.randomUUID();
    private final UUID p3 = UUID.randomUUID();

    @Test
    @DisplayName("CA02, CA03: Deve percorrer a sequência na ordem e retornar ao primeiro após o último")
    void shouldWrapFromLastToFirstEligiblePlayer() {
        CircularPlayerOrder order = new CircularPlayerOrder(List.of(p1, p2, p3));

        assertEquals(p2, order.nextAfter(p1, id -> true).orElseThrow());
        assertEquals(p3, order.nextAfter(p2, id -> true).orElseThrow());
        assertEquals(p1, order.nextAfter(p3, id -> true).orElseThrow());
    }

    @Test
    @DisplayName("Deve pular jogadores inelegíveis ao avançar ciclicamente")
    void shouldSkipIneligiblePlayers() {
        CircularPlayerOrder order = new CircularPlayerOrder(List.of(p1, p2, p3));
        Set<UUID> eligible = Set.of(p1, p3);

        assertEquals(p3, order.nextAfter(p1, eligible::contains).orElseThrow());
        assertEquals(p1, order.nextAfter(p3, eligible::contains).orElseThrow());
        assertEquals(p3, order.firstEligibleFrom(p2, eligible::contains).orElseThrow());
    }

    @Test
    @DisplayName("Deve rejeitar lista inválida com menos de dois jogadores ou duplicados")
    void shouldRejectInvalidOrder() {
        assertThrows(IllegalArgumentException.class, () -> new CircularPlayerOrder(List.of(p1)));
        assertThrows(IllegalArgumentException.class, () -> new CircularPlayerOrder(List.of(p1, p1)));
    }
}
