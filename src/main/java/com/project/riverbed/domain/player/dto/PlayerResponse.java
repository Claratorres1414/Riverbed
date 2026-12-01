package com.project.riverbed.domain.player.dto;

import com.project.riverbed.domain.user.User;

import java.util.UUID;

/**
 * DTO com os dados públicos de consulta de um jogador.
 */
public record PlayerResponse(
        UUID id,
        String name,
        String email
) {
    /**
     * Converte uma entidade User para a visão pública de jogador, omitindo dados sensíveis.
     */
    public static PlayerResponse from(User user) {
        return new PlayerResponse(
                user.getId(),
                user.getName(),
                user.getEmail()
        );
    }
}
