package com.project.riverbed.domain.mediator;

import com.project.riverbed.domain.card.entitys.Card;
import com.project.riverbed.domain.game.GamePlayer;
import com.project.riverbed.domain.game.repositorys.GamePlayerRepository;
import com.project.riverbed.domain.player.exception.PlayerNotFoundException;
import com.project.riverbed.domain.pot.DistributePotCommand;
import com.project.riverbed.domain.pot.Pot;
import com.project.riverbed.domain.pot.PotRepository;
import com.project.riverbed.domain.round.dtos.WinnerDTO;
import com.project.riverbed.domain.round.dtos.WinnerResponse;
import com.project.riverbed.domain.round.entitys.Round;
import com.project.riverbed.domain.round.entitys.RoundPlayerCard;
import com.project.riverbed.domain.round.enums.RoundStatus;
import com.project.riverbed.domain.round.exceptions.RoundNotFoundException;
import com.project.riverbed.domain.round.repositorys.RoundPlayerCardRepository;
import com.project.riverbed.domain.round.repositorys.RoundRepository;
import com.project.riverbed.domain.round.services.RoundWinnerDeterminationService;
import com.project.riverbed.domain.wallet.TableWallets;
import com.project.riverbed.domain.wallet.TableWalletsManager;
import jakarta.transaction.NotSupportedException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class RoundMediatorImpl implements RoundMediator {
    private final RoundWinnerDeterminationService roundWinnerDeterminationService;
    private final RoundRepository roundRepository;
    private final RoundPlayerCardRepository roundPlayerCardRepository;
    private final GamePlayerRepository gamePlayerRepository;
    private final PotRepository potRepository;
    private final TableWalletsManager tableWalletsManager;

    @Transactional
    @Override
    public WinnerResponse endRound(UUID roundId, Map<UUID, List<Card>> tempTableCards) {

        Round round = roundRepository.findById(roundId)
                .orElseThrow(() -> new RoundNotFoundException(roundId));

        if (round.getStatus() != RoundStatus.EM_ANDAMENTO) {
            throw new IllegalStateException(
                    "Não é possível encerrar uma rodada que não está em andamento."
            );
        }

        List<GamePlayer> winners = roundWinnerDeterminationService.findWinners(
                round,
                getPlayerHands(round),
                getCommunityCards(round.getId(), tempTableCards)
        );

        List<WinnerDTO> winnerDTOs = winners.stream()
                .map(gamePlayer -> WinnerDTO.builder()
                        .playerId(gamePlayer.getPlayer().getId())
                        .username(gamePlayer.getPlayer().getUsername())
                        .build())
                .toList();

        Pot pot = potRepository.findById(roundId)
                .orElseThrow(() -> new IllegalStateException(
                        "Pote não encontrado para esta rodada."
                ));

        pot.close();

        TableWallets tableWallets = tableWalletsManager.get(round.getGame().getId());

        List<UUID> winnerIds = winners.stream()
                .map(gamePlayer -> gamePlayer.getPlayer().getId())
                .toList();

        DistributePotCommand distributePotCommand = new DistributePotCommand(pot, tableWallets, winnerIds);

        distributePotCommand.execute();

        potRepository.save(pot);
        round.setStatus(RoundStatus.ENCERRADA);
        round.setWinners(winners);
        roundRepository.save(round);


        return WinnerResponse.builder()
                .winners(winnerDTOs)
                .build();
    }

    private Map<GamePlayer, List<Card>> getPlayerHands(Round round) {
        try {
            List<GamePlayer> gamePlayers =
                    gamePlayerRepository.findByGameId(round.getGame().getId());

            try {
                List<RoundPlayerCard> roundPlayerCards =
                        roundPlayerCardRepository.findAllByRoundIdOrdered(round.getId());

                Map<UUID, GamePlayer> gamePlayersByPlayerId = gamePlayers.stream()
                        .collect(Collectors.toMap(
                                gamePlayer -> gamePlayer.getPlayer().getId(),
                                Function.identity()
                        ));

                Map<GamePlayer, List<Card>> playerHands = new HashMap<>();

                for (RoundPlayerCard roundPlayerCard : roundPlayerCards) {
                    UUID playerId = roundPlayerCard.getPlayer().getId();

                    GamePlayer gamePlayer = gamePlayersByPlayerId.get(playerId);

                    if (gamePlayer == null) {
                        throw new IllegalStateException("Id do jogador não pode ser nulo");
                    }

                    playerHands.computeIfAbsent(gamePlayer, key -> new ArrayList<>())
                            .add(roundPlayerCard.getCard());
                }

                return playerHands;
            } catch (Exception e) {
                throw new NotSupportedException("Cartas não encontradas para operação");
            }
        } catch (Exception e) {
            throw new PlayerNotFoundException("Players não conseguiram ser listados");
        }
    }

    private List<Card> getCommunityCards(UUID roundId, Map<UUID, List<Card>> tempTableCards) {
        List<Card> cards = tempTableCards.get(roundId);

        if (cards == null) {
            throw new IllegalStateException(
                    "As cartas comunitárias ainda não foram distribuídas para esta rodada."
            );
        }

        return cards;
    }
}
