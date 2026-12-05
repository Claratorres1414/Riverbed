package com.project.riverbed.domain.player.service;

import com.project.riverbed.domain.player.dto.PlayerResponse;
import com.project.riverbed.domain.player.exception.PlayerNotFoundException;
import com.project.riverbed.domain.user.User;
import com.project.riverbed.domain.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Serviço responsável pelas consultas e validações de existência de jogadores.
 */
@Service
@RequiredArgsConstructor
public class PlayerQueryService {

    private final UserService userService;

    /**
     * Consulta os dados públicos de um jogador pelo seu identificador.
     */
    @Transactional(readOnly = true)
    public PlayerResponse findById(UUID playerId) {
        return PlayerResponse.from(findUserById(playerId));
    }

    /**
     * Consulta os dados públicos de um jogador pelo seu e-mail.
     */
    @Transactional(readOnly = true)
    public PlayerResponse findByEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new PlayerNotFoundException();
        }

        String normalizedEmail = email.trim().toLowerCase();
        User user = userService.findByEmail(normalizedEmail)
                .orElseThrow(PlayerNotFoundException::new);

        return PlayerResponse.from(user);
    }

    /**
     * Verifica se existe um jogador cadastrado com o identificador informado.
     */
    @Transactional(readOnly = true)
    public boolean existsById(UUID playerId) {
        return playerId != null && userService.existsById(playerId);
    }

    /**
     * Garante que o jogador exista no sistema, lançando PlayerNotFoundException caso contrário.
     */
    @Transactional(readOnly = true)
    public void validateExists(UUID playerId) {
        if (!existsById(playerId)) {
            throw new PlayerNotFoundException();
        }
    }

    /**
     * Recupera a entidade User associada ao jogador para operações internas que exigem relacionamento JPA.
     */
    @Transactional(readOnly = true)
    public User findEntityById(UUID playerId) {
        return findUserById(playerId);
    }

    private User findUserById(UUID playerId) {
        if (playerId == null) {
            throw new PlayerNotFoundException();
        }

        return userService.findById(playerId)
                .orElseThrow(PlayerNotFoundException::new);
    }
}
