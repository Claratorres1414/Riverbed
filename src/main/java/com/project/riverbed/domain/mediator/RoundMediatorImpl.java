package com.project.riverbed.domain.mediator;

import com.project.riverbed.domain.card.entitys.Card;
import com.project.riverbed.domain.game.GamePlayer;
import com.project.riverbed.domain.game.repositorys.GamePlayerRepository;
import com.project.riverbed.domain.pot.DistributePotCommand;
import com.project.riverbed.domain.pot.Pot;
import com.project.riverbed.domain.pot.PotRepository;
import com.project.riverbed.domain.round.dtos.WinnerDTO;
import com.project.riverbed.domain.round.dtos.WinnerResponse;
import com.project.riverbed.domain.round.entitys.Round;
import com.project.riverbed.domain.round.entitys.RoundPlayerCard;
import com.project.riverbed.domain.round.enums.RoundStatus;
import com.project.riverbed.domain.round.exceptions.RoundNotFoundException;
import com.project.riverbed.domain.round.lifecycle.RoundLifecycleSnapshot;
import com.project.riverbed.domain.round.lifecycle.RoundPhase;
import com.project.riverbed.domain.round.repositorys.RoundPlayerCardRepository;
import com.project.riverbed.domain.round.repositorys.RoundRepository;
import com.project.riverbed.domain.round.services.RoundWinnerDeterminationService;
import com.project.riverbed.domain.wallet.TableWallets;
import com.project.riverbed.domain.wallet.TableWalletsManager;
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
    public WinnerResponse endRound(UUID roundId, RoundLifecycleSnapshot lifecycle) {
        Objects.requireNonNull(
                        lifecycle,
                        "O estado do ciclo de vida é obrigatório."
                );

                if (!roundId.equals(lifecycle.roundId())) {
                throw new IllegalArgumentException(
                        "O estado informado pertence a outra rodada."
                );
                }

                if (lifecycle.phase() != RoundPhase.SHOWDOWN
                        || !lifecycle.awaitingWinnerVerification()) {
                throw new IllegalStateException(
                        "A rodada precisa estar no Showdown para verificar o vencedor."
                );
                }

                if (lifecycle.activePlayers() == null
                        || lifecycle.activePlayers().isEmpty()) {
                throw new IllegalStateException(
                        "Não há jogadores ativos para receber o pote."
                );
                }

                if (!lifecycle.decidedByFold()
                        && (lifecycle.communityCards() == null
                        || lifecycle.communityCards().size() != 5)) {
                throw new IllegalStateException(
                        "A verificação do vencedor exige as cinco cartas comunitárias."
                );
                }

                Round round = roundRepository.findById(roundId)
                        .orElseThrow(() -> new RoundNotFoundException(roundId));

                if (round.getStatus() != RoundStatus.EM_ANDAMENTO) {
                throw new IllegalStateException(
                        "Não é possível encerrar uma rodada que não está em andamento."
                );
                }

        List<GamePlayer> winners;
        if (lifecycle.decidedByFold()) {
            // Quando todos menos um jogador desistem, não há necessidade de avaliar mãos.
            winners = findGamePlayers(round, lifecycle.activePlayers());
        } else {
            if (lifecycle.communityCards().size() != 5) {
                throw new IllegalStateException(
                        "A verificação do vencedor exige as cinco cartas comunitárias."
                );
            }
            Map<GamePlayer, List<Card>> activeHands = getPlayerHands(round, lifecycle.activePlayers());
            winners = roundWinnerDeterminationService.findWinners(
                    round, activeHands, lifecycle.communityCards()
            );
        }

        if (winners.isEmpty()) {
            throw new IllegalStateException("Não foi possível determinar um vencedor para a rodada.");
        }

        List<WinnerDTO> winnerDTOs = winners.stream()
                .map(gamePlayer -> WinnerDTO.builder()
                        .playerId(gamePlayer.getPlayer().getId())
                        .username(gamePlayer.getPlayer().getUsername())
                        .build())
                .toList();

        Pot pot = potRepository.findById(roundId)
                .orElseThrow(() -> new IllegalStateException("Pote não encontrado para esta rodada."));
        pot.close();

        TableWallets tableWallets = tableWalletsManager.get(round.getGame().getId());
        List<UUID> winnerIds = winners.stream()
                .map(gamePlayer -> gamePlayer.getPlayer().getId())
                .toList();

        new DistributePotCommand(pot, tableWallets, winnerIds).execute();

        potRepository.save(pot);
        round.setStatus(RoundStatus.ENCERRADA);
        round.setWinners(winners);
        roundRepository.save(round);

        return WinnerResponse.builder().winners(winnerDTOs).build();
    }

    private List<GamePlayer> findGamePlayers(Round round, List<UUID> playerIds) {
        List<GamePlayer> gamePlayers = gamePlayerRepository.findByGameId(round.getGame().getId());
        Map<UUID, GamePlayer> byPlayerId = gamePlayers.stream()
                .collect(Collectors.toMap(
                        gp -> gp.getPlayer().getId(),
                        Function.identity()
                ));
        return playerIds.stream()
                .map(id -> {
                    GamePlayer player = byPlayerId.get(id);
                    if (player == null) {
                        throw new IllegalStateException("Jogador ativo não encontrado na partida: " + id);
                    }
                    return player;
                })
                .toList();
    }

    private Map<GamePlayer, List<Card>> getPlayerHands(Round round, List<UUID> activePlayerIds) {
        List<GamePlayer> activePlayers = findGamePlayers(round, activePlayerIds);
        Map<UUID, GamePlayer> byPlayerId = activePlayers.stream()
                .collect(Collectors.toMap(gp -> gp.getPlayer().getId(), Function.identity()));

        List<RoundPlayerCard> cards = roundPlayerCardRepository.findAllByRoundIdOrdered(round.getId());
        Map<GamePlayer, List<Card>> hands = new LinkedHashMap<>();
        for (UUID playerId : activePlayerIds) {
            GamePlayer gamePlayer = byPlayerId.get(playerId);
            hands.put(gamePlayer, new ArrayList<>());
        }
        for (RoundPlayerCard roundPlayerCard : cards) {
            UUID playerId = roundPlayerCard.getPlayer().getId();
            GamePlayer gamePlayer = byPlayerId.get(playerId);
            if (gamePlayer != null) {
                hands.get(gamePlayer).add(roundPlayerCard.getCard());
            }
        }
        return hands;
    }
}
