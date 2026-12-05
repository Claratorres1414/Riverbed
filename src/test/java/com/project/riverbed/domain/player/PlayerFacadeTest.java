package com.project.riverbed.domain.player;

import com.project.riverbed.domain.player.dto.PlayerRegistrationRequest;
import com.project.riverbed.domain.player.dto.PlayerRegistrationResponse;
import com.project.riverbed.domain.player.dto.PlayerResponse;
import com.project.riverbed.domain.player.exception.PlayerNotFoundException;
import com.project.riverbed.domain.player.facade.PlayerFacade;
import com.project.riverbed.domain.player.service.PlayerQueryService;
import com.project.riverbed.domain.player.service.PlayerRegistrationService;
import com.project.riverbed.domain.user.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlayerFacadeTest {

    @Mock
    private PlayerRegistrationService playerRegistrationService;

    @Mock
    private PlayerQueryService playerQueryService;

    @InjectMocks
    private PlayerFacade playerFacade;

    @Test
    @DisplayName("Deve delegar o cadastro de jogador ao PlayerRegistrationService")
    void shouldDelegateRegisterToRegistrationService() {
        PlayerRegistrationRequest request = new PlayerRegistrationRequest("Alice", "alice@example.com", "secret123");
        PlayerRegistrationResponse expected = new PlayerRegistrationResponse(UUID.randomUUID());
        when(playerRegistrationService.register(request)).thenReturn(expected);

        PlayerRegistrationResponse result = playerFacade.register(request);

        assertEquals(expected, result);
        verify(playerRegistrationService).register(request);
        verifyNoInteractions(playerQueryService);
    }

    @Test
    @DisplayName("Deve delegar consulta de jogador por id e por e-mail ao PlayerQueryService")
    void shouldDelegateQueriesToQueryService() {
        UUID playerId = UUID.randomUUID();
        PlayerResponse expected = new PlayerResponse(playerId, "Alice", "alice@example.com");

        when(playerQueryService.findById(playerId)).thenReturn(expected);
        when(playerQueryService.findByEmail("alice@example.com")).thenReturn(expected);

        assertEquals(expected, playerFacade.findById(playerId));
        assertEquals(expected, playerFacade.findByEmail("alice@example.com"));
        verify(playerQueryService).findById(playerId);
        verify(playerQueryService).findByEmail("alice@example.com");
        verifyNoInteractions(playerRegistrationService);
    }

    @Test
    @DisplayName("Deve delegar operações de verificação e referência de domínio ao PlayerQueryService")
    void shouldDelegateDomainOperationsToQueryService() {
        UUID playerId = UUID.randomUUID();
        User user = User.builder().id(playerId).name("Alice").build();

        when(playerQueryService.existsById(playerId)).thenReturn(true);
        when(playerQueryService.findEntityById(playerId)).thenReturn(user);
        doThrow(new PlayerNotFoundException()).when(playerQueryService).validateExists(any());

        assertTrue(playerFacade.existsById(playerId));
        assertSame(user, playerFacade.findPlayerEntityById(playerId));
        assertThrows(PlayerNotFoundException.class, () -> playerFacade.validatePlayerExists(playerId));

        verify(playerQueryService).existsById(playerId);
        verify(playerQueryService).findEntityById(playerId);
        verify(playerQueryService).validateExists(playerId);
    }
}
