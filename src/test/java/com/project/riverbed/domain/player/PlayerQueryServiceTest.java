package com.project.riverbed.domain.player;

import com.project.riverbed.domain.player.dto.PlayerResponse;
import com.project.riverbed.domain.player.exception.PlayerNotFoundException;
import com.project.riverbed.domain.player.service.PlayerQueryService;
import com.project.riverbed.domain.user.User;
import com.project.riverbed.domain.user.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlayerQueryServiceTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private PlayerQueryService playerQueryService;

    @Test
    @DisplayName("Deve consultar jogador por id e retornar DTO público sem senha")
    void shouldFindPlayerById() {
        UUID playerId = UUID.randomUUID();
        User user = User.builder()
                .id(playerId)
                .name("Jogador")
                .email("jogador@example.com")
                .password("secret-hash")
                .build();

        when(userService.findById(playerId)).thenReturn(Optional.of(user));

        PlayerResponse response = playerQueryService.findById(playerId);

        assertEquals(playerId, response.id());
        assertEquals("Jogador", response.name());
        assertEquals("jogador@example.com", response.email());
    }

    @Test
    @DisplayName("Deve lançar PlayerNotFoundException ao consultar jogador inexistente por id")
    void shouldThrowWhenPlayerNotFoundById() {
        UUID playerId = UUID.randomUUID();
        when(userService.findById(playerId)).thenReturn(Optional.empty());

        assertThrows(PlayerNotFoundException.class, () -> playerQueryService.findById(playerId));
    }

    @Test
    @DisplayName("Deve lançar PlayerNotFoundException quando id for nulo")
    void shouldThrowWhenIdIsNull() {
        assertThrows(PlayerNotFoundException.class, () -> playerQueryService.findById(null));
        assertThrows(PlayerNotFoundException.class, () -> playerQueryService.findEntityById(null));
        assertFalse(playerQueryService.existsById(null));
        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("Deve normalizar e-mail ao consultar jogador por e-mail")
    void shouldFindPlayerByEmailNormalized() {
        UUID playerId = UUID.randomUUID();
        User user = User.builder()
                .id(playerId)
                .name("Jogador")
                .email("jogador@example.com")
                .build();

        when(userService.findByEmail("jogador@example.com")).thenReturn(Optional.of(user));

        PlayerResponse response = playerQueryService.findByEmail("  JOGADOR@EXAMPLE.COM ");

        assertEquals(playerId, response.id());
        assertEquals("Jogador", response.name());
        assertEquals("jogador@example.com", response.email());
        verify(userService).findByEmail("jogador@example.com");
    }

    @Test
    @DisplayName("Deve lançar PlayerNotFoundException ao consultar por e-mail inválido ou inexistente")
    void shouldThrowWhenEmailBlankOrNotFound() {
        assertThrows(PlayerNotFoundException.class, () -> playerQueryService.findByEmail(null));
        assertThrows(PlayerNotFoundException.class, () -> playerQueryService.findByEmail("   "));

        when(userService.findByEmail("missing@example.com")).thenReturn(Optional.empty());
        assertThrows(PlayerNotFoundException.class, () -> playerQueryService.findByEmail("missing@example.com"));
    }

    @Test
    @DisplayName("Deve validar existência de jogador corretamente")
    void shouldValidatePlayerExists() {
        UUID existingId = UUID.randomUUID();
        UUID missingId = UUID.randomUUID();

        when(userService.existsById(existingId)).thenReturn(true);
        when(userService.existsById(missingId)).thenReturn(false);

        assertTrue(playerQueryService.existsById(existingId));
        assertFalse(playerQueryService.existsById(missingId));
        assertDoesNotThrow(() -> playerQueryService.validateExists(existingId));
        assertThrows(PlayerNotFoundException.class, () -> playerQueryService.validateExists(missingId));
    }

    @Test
    @DisplayName("Deve retornar entidade User ao consultar entidade do jogador para o domínio")
    void shouldFindEntityById() {
        UUID playerId = UUID.randomUUID();
        User user = User.builder().id(playerId).name("Jogador").build();

        when(userService.findById(playerId)).thenReturn(Optional.of(user));

        User result = playerQueryService.findEntityById(playerId);

        assertSame(user, result);
    }
}
