
package com.project.riverbed.domain.round.services;

import com.project.riverbed.domain.card.entitys.Card;
import com.project.riverbed.domain.betting.BettingService;
import com.project.riverbed.domain.betting.BettingActionRecord;
import com.project.riverbed.domain.betting.BettingActionType;
import com.project.riverbed.domain.betting.BettingStageResult;
import com.project.riverbed.domain.betting.BettingStageStatus;
import com.project.riverbed.domain.betting.BettingStage;
import com.project.riverbed.domain.betting.PokerPositions;
import com.project.riverbed.domain.card.facade.CardDeckFacade;
import com.project.riverbed.domain.game.Game;
import com.project.riverbed.domain.game.GameStatus;
import com.project.riverbed.domain.game.exceptions.GameNotFoundException;
import com.project.riverbed.domain.game.exceptions.InsufficientPlayersException;
import com.project.riverbed.domain.game.repositorys.GamePlayerRepository;
import com.project.riverbed.domain.game.repositorys.GameRepository;
import com.project.riverbed.domain.mediator.RoundMediator;
import com.project.riverbed.domain.player.facade.PlayerFacade;
import com.project.riverbed.domain.pot.Pot;
import com.project.riverbed.domain.pot.PotRepository;
import com.project.riverbed.domain.round.dtos.PrivateCardsResponse;
import com.project.riverbed.domain.round.lifecycle.RoundLifecycleSnapshot;
import com.project.riverbed.domain.round.dtos.RoundStartResponse;
import com.project.riverbed.domain.round.dtos.TableCardsResponse;
import com.project.riverbed.domain.round.dtos.WinnerResponse;
import com.project.riverbed.domain.round.entitys.Round;
import com.project.riverbed.domain.round.entitys.RoundPlayerCard;
import com.project.riverbed.domain.round.enums.RoundStatus;
import com.project.riverbed.domain.round.exceptions.PlayerNotInRoundException;
import com.project.riverbed.domain.round.exceptions.RoundNotFoundException;
import com.project.riverbed.domain.round.repositorys.RoundPlayerCardRepository;
import com.project.riverbed.domain.round.lifecycle.RoundLifecycleService;
import com.project.riverbed.domain.round.repositorys.RoundRepository;
import com.project.riverbed.domain.user.User;
import com.project.riverbed.domain.wallet.TableWalletsManager;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RoundService {

    private final RoundRepository roundRepository;
    private final GameRepository gameRepository;
    private final GamePlayerRepository gamePlayerRepository;
    private final CardDeckFacade cardDeckFacade;
    private final RoundPlayerCardRepository roundPlayerCardRepository;
    private final PlayerFacade playerFacade;
    private final PotRepository potRepository;
    private final TableWalletsManager tableWalletsManager;
    private final RoundMediator roundMediator;
    private final RoundLifecycleService roundLifecycleService;
    private final BettingService bettingService;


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

        List<com.project.riverbed.domain.game.GamePlayer> seatedPlayers =
                gamePlayerRepository.findByGameIdOrderBySeatNumberAsc(gameId);
        List<UUID> playerIds = seatedPlayers.stream()
                .map(player -> player.getPlayer().getId())
                .toList();

        if (playerIds.size() < 2) {
            throw new InsufficientPlayersException();
        }

        int dealerSeat = game.getDealerSeat() == null ? 0 : game.getDealerSeat();
        List<PokerPositions.Seat> seats = seatedPlayers.stream()
                .map(player -> new PokerPositions.Seat(
                        player.getSeatNumber(), player.getPlayer().getId()))
                .toList();
        PokerPositions positions = PokerPositions.calculate(seats, dealerSeat);

        // Guarda o próximo Dealer para a próxima rodada. O assento atual é usado nesta rodada.
        int nextDealerSeat = seats.stream()
                .mapToInt(PokerPositions.Seat::seatNumber)
                .filter(seat -> seat > dealerSeat)
                .min()
                .orElseGet(() -> seats.stream()
                        .mapToInt(PokerPositions.Seat::seatNumber)
                        .min().orElseThrow());
        game.setDealerSeat(nextDealerSeat);
        gameRepository.save(game);

        Round round = Round.builder()
                .game(game)
                .status(RoundStatus.EM_ANDAMENTO)
                .cardsDistributed(false)
                .build();

        round = roundRepository.save(round);

        Pot pot = new Pot(round.getId());

        potRepository.save(pot);
        var wallets = tableWalletsManager.initialize(gameId, playerIds);
        java.util.Map<BettingStage, UUID> startingPlayers = java.util.Map.of(
                BettingStage.PRE_FLOP, positions.preFlopFirstPlayerId(),
                BettingStage.FLOP, positions.postFlopFirstPlayerId(),
                BettingStage.TURN, positions.postFlopFirstPlayerId(),
                BettingStage.RIVER, positions.postFlopFirstPlayerId()
        );
        bettingService.startRoundBetting(
                round.getId(), playerIds, startingPlayers, wallets, pot
        );

        Map<UUID, List<Card>> distribution =
                cardDeckFacade.distributeCards(round.getId(), playerIds);

        persist(distribution, round);

        round.setCardsDistributed(true);
        roundRepository.save(round);

        roundLifecycleService.start(round.getId(), playerIds);

        // Se a etapa já nascer encerrada (ex.: jogadores sem fichas), sincroniza o board.
        synchronizeRoundAfterBettingStage(round.getId(), bettingService.getCurrentStageResult(round.getId()));

        return new RoundStartResponse(
                round.getId(),
                round.getStatus(),
                distribution
        );
    }

    public TableCardsResponse getAllTableCards(UUID roundId) {
        roundRepository.findById(roundId)
                .orElseThrow(() -> new RoundNotFoundException(roundId));

        // O ciclo de vida é a única fonte das cartas comunitárias (Flop, Turn e River).
        return TableCardsResponse.from(roundLifecycleService.getState(roundId).communityCards());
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
        bettingService.removeRound(roundId);
        roundLifecycleService.remove(roundId);
    }

    /** Executa uma ação e sincroniza o estado das apostas com a fase da rodada. */
    @Transactional
    public BettingActionRecord executeBettingAction(
            UUID roundId, UUID playerId, BettingActionType actionType, long amount
    ) {
        BettingActionRecord action = bettingService.executeAction(roundId, playerId, actionType, amount);

        if (actionType == BettingActionType.FOLD) {
            roundLifecycleService.recordBettingFold(roundId, playerId);
        }

        BettingStageResult result = bettingService.getCurrentStageResult(roundId);
        synchronizeRoundAfterBettingStage(roundId, result);
        return action;
    }

    /** Consulta o estado consolidado das fases e cartas comunitárias. */
    public RoundLifecycleSnapshot getLifecycle(UUID roundId) {
        return roundLifecycleService.getState(roundId);
    }

    private void synchronizeRoundAfterBettingStage(UUID roundId, BettingStageResult result) {
        if (result.status() != BettingStageStatus.ENCERRADA) {
            return;
        }

        RoundLifecycleSnapshot lifecycle = roundLifecycleService.getState(roundId);
        if (lifecycle.phase() == com.project.riverbed.domain.round.lifecycle.RoundPhase.SHOWDOWN) {
            return;
        }

        if (result.roundDecidedByFold()) {
            // O último Fold já levou o ciclo de vida ao Showdown.
            return;
        }

        if (!result.canContinueBettingInNextStages()) {
            // Todos os jogadores restantes estão em All-in (ou não há ações possíveis).
            roundLifecycleService.runOutBoard(roundId);
            return;
        }

        if (result.stage() == BettingStage.RIVER) {
            roundLifecycleService.advanceAfterBettingStage(roundId);
            return;
        }

        // A próxima etapa de apostas e a próxima fase do board avançam juntas.
        bettingService.advanceToNextStage(roundId);
        roundLifecycleService.advanceAfterBettingStage(roundId);
    }

    @Transactional
    public WinnerResponse endRound(UUID roundId) {
        RoundLifecycleSnapshot lifecycle = roundLifecycleService.getState(roundId);
        WinnerResponse response = roundMediator.endRound(roundId, lifecycle);

        cardDeckFacade.removeDeck(roundId);
        bettingService.removeRound(roundId);
        roundLifecycleService.remove(roundId);
        return response;
    }

    private void persist(Map<UUID, List<Card>> distribution, Round round) {
        List<RoundPlayerCard> roundCards = new ArrayList<>();

        for (Map.Entry<UUID, List<Card>> entry : distribution.entrySet()) {
            UUID playerId = entry.getKey();
            List<Card> cards = entry.getValue();

            User player = playerFacade.findPlayerEntityById(playerId);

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
}
