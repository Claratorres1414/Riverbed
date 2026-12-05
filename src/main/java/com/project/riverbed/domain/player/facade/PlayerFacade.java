package com.project.riverbed.domain.player.facade;

import com.project.riverbed.domain.player.dto.PlayerRegistrationRequest;
import com.project.riverbed.domain.player.dto.PlayerRegistrationResponse;
import com.project.riverbed.domain.player.dto.PlayerResponse;
import com.project.riverbed.domain.player.service.PlayerQueryService;
import com.project.riverbed.domain.player.service.PlayerRegistrationService;
import com.project.riverbed.domain.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Fachada para centralizar o acesso às operações de cadastro, consulta e validação de jogadores.
 */
@Component
@RequiredArgsConstructor
public class PlayerFacade {

    private final PlayerRegistrationService playerRegistrationService;
    private final PlayerQueryService playerQueryService;

    /**
     * Realiza o cadastro de um novo jogador.
     */
    public PlayerRegistrationResponse register(PlayerRegistrationRequest request) {
        return playerRegistrationService.register(request);
    }

    /**
     * Consulta os dados públicos de um jogador pelo identificador único.
     */
    public PlayerResponse findById(UUID playerId) {
        return playerQueryService.findById(playerId);
    }

    /**
     * Consulta os dados públicos de um jogador pelo e-mail.
     */
    public PlayerResponse findByEmail(String email) {
        return playerQueryService.findByEmail(email);
    }

    /**
     * Verifica se um jogador existe pelo identificador único.
     */
    public boolean existsById(UUID playerId) {
        return playerQueryService.existsById(playerId);
    }

    /**
     * Valida a existência do jogador, lançando PlayerNotFoundException caso não exista.
     */
    public void validatePlayerExists(UUID playerId) {
        playerQueryService.validateExists(playerId);
    }

    /**
     * Recupera a referência de entidade User do jogador para associações de domínio em outros subsistemas.
     */
    public User findPlayerEntityById(UUID playerId) {
        return playerQueryService.findEntityById(playerId);
    }
}
