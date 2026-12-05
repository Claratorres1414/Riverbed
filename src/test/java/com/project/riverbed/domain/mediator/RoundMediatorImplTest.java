package com.project.riverbed.domain.mediator;

import com.project.riverbed.domain.card.entitys.Card;
import com.project.riverbed.domain.game.Game;
import com.project.riverbed.domain.game.GamePlayer;
import com.project.riverbed.domain.game.repositorys.GamePlayerRepository;
import com.project.riverbed.domain.pot.Pot;
import com.project.riverbed.domain.pot.PotRepository;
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
import com.project.riverbed.domain.user.User;
import com.project.riverbed.domain.wallet.TableWallets;
import com.project.riverbed.domain.wallet.TableWalletsManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoundMediatorImplTest {

    @Mock private RoundWinnerDeterminationService winnerDeterminationService;
    @Mock private RoundRepository roundRepository;
    @Mock private RoundPlayerCardRepository roundPlayerCardRepository;
    @Mock private GamePlayerRepository gamePlayerRepository;
    @Mock private PotRepository potRepository;
    @Mock private TableWalletsManager tableWalletsManager;
    @Mock private Round round;
    @Mock private Game game;
    @Mock private Pot pot;
    @Mock private TableWallets tableWallets;
    @Mock private GamePlayer winner;
    @Mock private User user;
    @Mock private Card privateCard1;
    @Mock private Card privateCard2;
    @Mock private RoundPlayerCard roundPlayerCard1;
    @Mock private RoundPlayerCard roundPlayerCard2;

    @InjectMocks private RoundMediatorImpl mediator;

    private UUID roundId;
    private UUID gameId;
    private UUID playerId;
    private List<Card> communityCards;
    private RoundLifecycleSnapshot showdown;

    @BeforeEach
    void setUp() {
        roundId = UUID.randomUUID();
        gameId = UUID.randomUUID();
        playerId = UUID.randomUUID();
        communityCards = List.of(mock(Card.class), mock(Card.class), mock(Card.class), mock(Card.class), mock(Card.class));
        showdown = snapshot(communityCards, List.of(playerId), List.of(), false);

        lenient().when(round.getId()).thenReturn(roundId);
        lenient().when(round.getGame()).thenReturn(game);
        lenient().when(game.getId()).thenReturn(gameId);
        lenient().when(winner.getPlayer()).thenReturn(user);
        lenient().when(user.getId()).thenReturn(playerId);
        lenient().when(user.getUsername()).thenReturn("player1");
        lenient().when(roundPlayerCard1.getPlayer()).thenReturn(user);
        lenient().when(roundPlayerCard1.getCard()).thenReturn(privateCard1);
        lenient().when(roundPlayerCard2.getPlayer()).thenReturn(user);
        lenient().when(roundPlayerCard2.getCard()).thenReturn(privateCard2);
    }

    @Test
    void shouldEndRoundAndDistributePot() {
        arrangeRoundAndPot();
        when(gamePlayerRepository.findByGameId(gameId)).thenReturn(List.of(winner));
        when(roundPlayerCardRepository.findAllByRoundIdOrdered(roundId))
                .thenReturn(List.of(roundPlayerCard1, roundPlayerCard2));
        when(winnerDeterminationService.findWinners(eq(round), anyMap(), eq(communityCards)))
                .thenReturn(List.of(winner));

        WinnerResponse response = mediator.endRound(roundId, showdown);

        assertNotNull(response);
        assertEquals(1, response.getWinners().size());
        assertEquals(playerId, response.getWinners().getFirst().getPlayerId());
        verify(winnerDeterminationService).findWinners(eq(round), anyMap(), eq(communityCards));
        verify(pot).close();
        verify(potRepository).save(pot);
        verify(round).setStatus(RoundStatus.ENCERRADA);
        verify(round).setWinners(List.of(winner));
        verify(roundRepository).save(round);
    }

    @Test
    void shouldAwardPotToLastActivePlayerWhenRoundWasDecidedByFold() {
        RoundLifecycleSnapshot decidedByFold = snapshot(List.of(), List.of(playerId), List.of(UUID.randomUUID()), true);
        arrangeRoundAndPot();
        when(gamePlayerRepository.findByGameId(gameId)).thenReturn(List.of(winner));

        WinnerResponse response = mediator.endRound(roundId, decidedByFold);

        assertEquals(1, response.getWinners().size());
        verify(winnerDeterminationService, never()).findWinners(any(), anyMap(), anyList());
        verify(pot).close();
        verify(roundRepository).save(round);
    }

    @Test
    void shouldThrowWhenRoundDoesNotExist() {
        when(roundRepository.findById(roundId)).thenReturn(Optional.empty());
        assertThrows(RoundNotFoundException.class, () -> mediator.endRound(roundId, showdown));
        verify(roundRepository, never()).save(any());
    }

    @Test
    void shouldThrowWhenRoundIsAlreadyClosed() {
        when(roundRepository.findById(roundId)).thenReturn(Optional.of(round));
        when(round.getStatus()).thenReturn(RoundStatus.ENCERRADA);
        assertThrows(IllegalStateException.class, () -> mediator.endRound(roundId, showdown));
        verifyNoInteractions(winnerDeterminationService, potRepository);
    }

    @Test
    void shouldRejectEndRoundBeforeShowdown() {
        RoundLifecycleSnapshot preFlop = new RoundLifecycleSnapshot(
                roundId, RoundPhase.PRE_FLOP, List.of(), List.of(playerId), List.of(), List.of(playerId), false, false
        );
        assertThrows(IllegalStateException.class, () -> mediator.endRound(roundId, preFlop));
        verifyNoInteractions(roundRepository, winnerDeterminationService, potRepository);
    }

    @Test
    void shouldRejectShowdownWithoutFiveCommunityCards() {
        RoundLifecycleSnapshot incomplete = snapshot(communityCards.subList(0, 4), List.of(playerId), List.of(), false);
        assertThrows(IllegalStateException.class, () -> mediator.endRound(roundId, incomplete));
        verifyNoInteractions(roundRepository, winnerDeterminationService, potRepository);
    }

    @Test
    void shouldThrowWhenPotDoesNotExist() {
        when(roundRepository.findById(roundId)).thenReturn(Optional.of(round));
        when(round.getStatus()).thenReturn(RoundStatus.EM_ANDAMENTO);
        when(gamePlayerRepository.findByGameId(gameId)).thenReturn(List.of(winner));
        when(roundPlayerCardRepository.findAllByRoundIdOrdered(roundId))
                .thenReturn(List.of(roundPlayerCard1, roundPlayerCard2));
        when(winnerDeterminationService.findWinners(eq(round), anyMap(), eq(communityCards)))
                .thenReturn(List.of(winner));
        when(potRepository.findById(roundId)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class, () -> mediator.endRound(roundId, showdown));
        verify(roundRepository, never()).save(any());
    }

    private void arrangeRoundAndPot() {
        when(roundRepository.findById(roundId)).thenReturn(Optional.of(round));
        when(round.getStatus()).thenReturn(RoundStatus.EM_ANDAMENTO);
        when(potRepository.findById(roundId)).thenReturn(Optional.of(pot));
        when(tableWalletsManager.get(gameId)).thenReturn(tableWallets);
    }

    private RoundLifecycleSnapshot snapshot(
            List<Card> cards, List<UUID> active, List<UUID> folded, boolean decidedByFold
    ) {
        return new RoundLifecycleSnapshot(
                roundId, RoundPhase.SHOWDOWN, cards, active, folded, List.of(), true, decidedByFold
        );
    }
}
