package com.project.riverbed.domain.round.services;

import com.project.riverbed.domain.card.entitys.Card;
import com.project.riverbed.domain.card.facade.CardDeckFacade;
import com.project.riverbed.domain.game.Game;
import com.project.riverbed.domain.game.GamePlayer;
import com.project.riverbed.domain.game.repositorys.GamePlayerRepository;
import com.project.riverbed.domain.game.repositorys.GameRepository;
import com.project.riverbed.domain.game.GameStatus;
import com.project.riverbed.domain.game.exceptions.GameNotFoundException;
import com.project.riverbed.domain.game.exceptions.InsufficientPlayersException;
import com.project.riverbed.domain.player.exception.PlayerNotFoundException;
import com.project.riverbed.domain.round.dtos.*;
import com.project.riverbed.domain.round.entitys.Round;
import com.project.riverbed.domain.round.entitys.RoundPlayerCard;
import com.project.riverbed.domain.round.enums.RoundStatus;
import com.project.riverbed.domain.round.exceptions.PlayerNotInRoundException;
import com.project.riverbed.domain.round.exceptions.RoundNotFoundException;
import com.project.riverbed.domain.round.repositorys.RoundPlayerCardRepository;
import com.project.riverbed.domain.round.repositorys.RoundRepository;
import com.project.riverbed.domain.user.User;
import com.project.riverbed.domain.user.UserRepository;
import jakarta.transaction.NotSupportedException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoundService {

    private final RoundRepository roundRepository;
    private final GameRepository gameRepository;
    private final GamePlayerRepository gamePlayerRepository;
    private final CardDeckFacade cardDeckFacade;
    private final RoundPlayerCardRepository roundPlayerCardRepository;
    private final UserRepository userRepository;

    private final Map<UUID, List<Card>> tempTableCards = new ConcurrentHashMap<>();
    private final RoundWinnerDeterminationService roundWinnerDeterminationService;

    @Transactional
    public RoundStartResponse startRound(UUID gameId) {
        Game game = gameRepository.findById(gameId)
                .orElseThrow(GameNotFoundException::new);

        if (game.getStatus() != GameStatus.EM_ANDAMENTO) {
            throw new IllegalStateException(
                    "Não é possível iniciar uma rodada: a partida não está em andamento."
            );
        }

        if (roundRepository.existsByGameIdAndStatus(
                gameId, RoundStatus.EM_ANDAMENTO)) {
            throw new IllegalStateException(
                    "Já existe uma rodada em andamento para esta partida."
            );
        }

        List<UUID> playerIds =
                gamePlayerRepository.findPlayerIdsByGameId(gameId);

        if (playerIds.size() < 2) {
            throw new InsufficientPlayersException();
        }

        Round round = Round.builder()
                .game(game)
                .status(RoundStatus.EM_ANDAMENTO)
                .cardsDistributed(false)
                .build();

        round = roundRepository.save(round);

        Map<UUID, List<Card>> distribution =
                cardDeckFacade.distributeCards(round.getId(), playerIds);

        persist(distribution, round);

        round.setCardsDistributed(true);
        roundRepository.save(round);

        return new RoundStartResponse(
                round.getId(),
                round.getStatus(),
                distribution
        );
    }

    public TableCardsResponse tempDistributeTableCards(UUID roundId) {
        roundRepository.findById(roundId)
                .orElseThrow(() -> new RoundNotFoundException(roundId));

        List<Card> cards =
                cardDeckFacade.distributeCommunityCards(roundId);

        tempTableCards.put(roundId, cards);

        return TableCardsResponse.from(cards);
    }

    public TableCardsResponse getAllTableCards(UUID roundId) {
        roundRepository.findById(roundId)
                .orElseThrow(() -> new RoundNotFoundException(roundId));

        List<Card> cards = tempTableCards.get(roundId);

        if (cards == null) {
            throw new IllegalStateException(
                    "As cartas comunitárias ainda não foram distribuídas para esta rodada."
            );
        }

        return TableCardsResponse.from(cards);
    }

    @Transactional
    public PrivateCardsResponse getPrivateCards(UUID roundId, UUID playerId) {
        Round round = roundRepository.findById(roundId)
                .orElseThrow(() -> new RoundNotFoundException(roundId));

        boolean playerParticipates = gamePlayerRepository
                .existsByGameIdAndPlayerId(round.getGame().getId(), playerId);

        if (!playerParticipates) {
            throw new PlayerNotInRoundException(playerId, roundId);
        }

        List<RoundPlayerCard> playerCards =
                roundPlayerCardRepository
                        .findByRoundIdAndPlayerIdOrderByPosition(roundId, playerId);

        List<PrivateCardsResponse.PrivateCardResponse> cards =
                playerCards.stream()
                        .map(roundPlayerCard ->
                                PrivateCardsResponse.PrivateCardResponse.from(
                                        roundPlayerCard.getCard()
                                )
                        )
                        .toList();

        return new PrivateCardsResponse(cards);
    }

    @Transactional
    public void truncate(UUID roundId) {
        Round round = roundRepository.findById(roundId)
                .orElseThrow(() -> new RoundNotFoundException(roundId));
        round.setStatus(RoundStatus.ENCERRADA);
        roundRepository.save(round);
        cardDeckFacade.removeDeck(roundId);
        tempTableCards.remove(roundId);
    }

    @Transactional
    public WinnerResponse endRound(UUID roundId) {
        Round round = roundRepository.findById(roundId)
                .orElseThrow(() -> new RoundNotFoundException(roundId));

        if (round.getStatus() != RoundStatus.EM_ANDAMENTO) {
            throw new IllegalStateException(
                    "Não é possível encerrar uma rodada que não está em andamento."
            );
        }

        List<GamePlayer> winners = roundWinnerDeterminationService.findWinners(
                getPlayerHands(round),
                getCommunityCards(round.getId())
        );

        List<WinnerDTO> winnerDTOs = winners.stream()
                .map(gamePlayer -> WinnerDTO.builder()
                        .playerId(gamePlayer.getPlayer().getId())
                        .username(gamePlayer.getPlayer().getUsername())
                        .build())
                .toList();

        round.setStatus(RoundStatus.ENCERRADA);
        round.setWinners(winners);
        roundRepository.save(round);
        cardDeckFacade.removeDeck(roundId);
        tempTableCards.remove(roundId);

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

    private void persist(Map<UUID, List<Card>> distribution, Round round) {
        List<RoundPlayerCard> roundCards = new ArrayList<>();

        for (Map.Entry<UUID, List<Card>> entry : distribution.entrySet()) {
            UUID playerId = entry.getKey();
            List<Card> cards = entry.getValue();

            User player = userRepository.findById(playerId)
                    .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado"));

            for (int i = 0; i < cards.size(); i++) {
                RoundPlayerCard roundPlayerCard = RoundPlayerCard.builder()
                        .round(round)
                        .player(player)
                        .card(cards.get(i))
                        .position((short) (i + 1))
                        .build();

                roundCards.add(roundPlayerCard);
            }
        }

        roundPlayerCardRepository.saveAll(roundCards);
    }

    private List<Card> getCommunityCards(UUID roundId) {
        List<Card> cards = tempTableCards.get(roundId);

        if (cards == null) {
            throw new IllegalStateException(
                    "As cartas comunitárias ainda não foram distribuídas para esta rodada."
            );
        }

        return cards;
    }
}