package com.project.riverbed.domain.mediator;

import com.project.riverbed.domain.card.entitys.Card;
import com.project.riverbed.domain.game.Game;
import com.project.riverbed.domain.game.GamePlayer;
import com.project.riverbed.domain.game.repositorys.GamePlayerRepository;
import com.project.riverbed.domain.player.exception.PlayerNotFoundException;
import com.project.riverbed.domain.pot.Pot;
import com.project.riverbed.domain.pot.PotRepository;
import com.project.riverbed.domain.round.dtos.WinnerResponse;
import com.project.riverbed.domain.round.entitys.Round;
import com.project.riverbed.domain.round.entitys.RoundPlayerCard;
import com.project.riverbed.domain.round.enums.RoundStatus;
import com.project.riverbed.domain.round.exceptions.RoundNotFoundException;
import com.project.riverbed.domain.round.repositorys.RoundPlayerCardRepository;
import com.project.riverbed.domain.round.repositorys.RoundRepository;
import com.project.riverbed.domain.round.services.RoundWinnerDeterminationService;
import com.project.riverbed.domain.user.User;
import com.project.riverbed.domain.wallet.TableWallets;
import com.project.riverbed.domain.wallet.TableWalletsManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoundMediatorImplTest {

    @Mock
    private RoundWinnerDeterminationService roundWinnerDeterminationService;

    @Mock
    private RoundRepository roundRepository;

    @Mock
    private RoundPlayerCardRepository roundPlayerCardRepository;

    @Mock
    private GamePlayerRepository gamePlayerRepository;

    @Mock
    private PotRepository potRepository;

    @Mock
    private TableWalletsManager tableWalletsManager;

    @Mock
    private Round round;

    @Mock
    private Game game;

    @Mock
    private Pot pot;

    @Mock
    private TableWallets tableWallets;

    @Mock
    private GamePlayer winner;

    @Mock
    private User player;

    @Mock
    private Card card1;

    @Mock
    private Card card2;

    @Mock
    private Card communityCard1;

    @Mock
    private Card communityCard2;

    @Mock
    private RoundPlayerCard roundPlayerCard1;

    @Mock
    private RoundPlayerCard roundPlayerCard2;

    @InjectMocks
    private RoundMediatorImpl mediator;

    private UUID roundId;
    private UUID gameId;
    private UUID playerId;

    private Map<UUID, List<Card>> tempTableCards;

    @BeforeEach
    void setUp() {
        roundId = UUID.randomUUID();
        gameId = UUID.randomUUID();
        playerId = UUID.randomUUID();

        tempTableCards = Map.of(
                roundId,
                List.of(communityCard1, communityCard2)
        );

        lenient().when(round.getId()).thenReturn(roundId);
        lenient().when(round.getGame()).thenReturn(game);
        lenient().when(game.getId()).thenReturn(gameId);

        lenient().when(winner.getPlayer()).thenReturn(player);
        lenient().when(player.getId()).thenReturn(playerId);
        lenient().when(player.getUsername()).thenReturn("player1");

        lenient().when(roundPlayerCard1.getPlayer()).thenReturn(player);
        lenient().when(roundPlayerCard1.getCard()).thenReturn(card1);

        lenient().when(roundPlayerCard2.getPlayer()).thenReturn(player);
        lenient().when(roundPlayerCard2.getCard()).thenReturn(card2);
    }

    @Test
    @DisplayName("Should successfully end round and distribute pot")
    void shouldEndRoundSuccessfully() {
        when(roundRepository.findById(roundId))
                .thenReturn(Optional.of(round));

        when(round.getStatus())
                .thenReturn(RoundStatus.EM_ANDAMENTO);

        when(gamePlayerRepository.findByGameId(gameId))
                .thenReturn(List.of(winner));

        when(roundPlayerCardRepository.findAllByRoundIdOrdered(roundId))
                .thenReturn(List.of(roundPlayerCard1, roundPlayerCard2));

        when(roundWinnerDeterminationService.findWinners(
                eq(round),
                anyMap(),
                eq(List.of(communityCard1, communityCard2))
        )).thenReturn(List.of(winner));

        when(potRepository.findById(roundId))
                .thenReturn(Optional.of(pot));

        when(tableWalletsManager.get(gameId))
                .thenReturn(tableWallets);

        WinnerResponse response = mediator.endRound(
                roundId,
                tempTableCards
        );

        assertNotNull(response);
        assertEquals(1, response.getWinners().size());
        assertEquals(playerId, response.getWinners().getFirst().getPlayerId());
        assertEquals("player1", response.getWinners().getFirst().getUsername());

        verify(roundWinnerDeterminationService).findWinners(
                eq(round),
                anyMap(),
                eq(List.of(communityCard1, communityCard2))
        );

        verify(pot).close();

        verify(potRepository).save(pot);

        verify(round).setStatus(RoundStatus.ENCERRADA);
        verify(round).setWinners(List.of(winner));

        verify(roundRepository).save(round);

        verify(tableWalletsManager).get(gameId);
    }

    @Test
    @DisplayName("Should throw exception when round does not exist")
    void shouldThrowExceptionWhenRoundDoesNotExist() {
        when(roundRepository.findById(roundId))
                .thenReturn(Optional.empty());

        assertThrows(
                RoundNotFoundException.class,
                () -> mediator.endRound(roundId, tempTableCards)
        );

        verify(roundRepository, never()).save(any());
        verify(potRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when round is already closed")
    void shouldThrowExceptionWhenRoundIsAlreadyClosed() {
        when(roundRepository.findById(roundId))
                .thenReturn(Optional.of(round));

        when(round.getStatus())
                .thenReturn(RoundStatus.ENCERRADA);

        assertThrows(
                IllegalStateException.class,
                () -> mediator.endRound(roundId, tempTableCards)
        );

        verifyNoInteractions(roundWinnerDeterminationService);
        verifyNoInteractions(potRepository);
        verify(roundRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when pot does not exist")
    void shouldThrowExceptionWhenPotDoesNotExist() {
        when(roundRepository.findById(roundId))
                .thenReturn(Optional.of(round));

        when(round.getStatus())
                .thenReturn(RoundStatus.EM_ANDAMENTO);

        when(gamePlayerRepository.findByGameId(gameId))
                .thenReturn(List.of(winner));

        when(roundPlayerCardRepository.findAllByRoundIdOrdered(roundId))
                .thenReturn(List.of(roundPlayerCard1, roundPlayerCard2));

        when(roundWinnerDeterminationService.findWinners(
                eq(round),
                anyMap(),
                anyList()
        )).thenReturn(List.of(winner));

        when(potRepository.findById(roundId))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> mediator.endRound(roundId, tempTableCards)
        );

        verify(pot, never()).close();
        verify(potRepository, never()).save(any());
        verify(roundRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when community cards are unavailable")
    void shouldThrowExceptionWhenCommunityCardsAreUnavailable() {
        when(roundRepository.findById(roundId))
                .thenReturn(Optional.of(round));

        when(round.getStatus())
                .thenReturn(RoundStatus.EM_ANDAMENTO);

        assertThrows(
                IllegalStateException.class,
                () -> mediator.endRound(roundId, Collections.emptyMap())
        );

        verifyNoInteractions(roundWinnerDeterminationService);
        verifyNoInteractions(potRepository);
        verify(roundRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when players cannot be retrieved")
    void shouldThrowExceptionWhenPlayersCannotBeRetrieved() {
        when(roundRepository.findById(roundId))
                .thenReturn(Optional.of(round));

        when(round.getStatus())
                .thenReturn(RoundStatus.EM_ANDAMENTO);

        when(gamePlayerRepository.findByGameId(gameId))
                .thenThrow(new RuntimeException());

        assertThrows(
                PlayerNotFoundException.class,
                () -> mediator.endRound(roundId, tempTableCards)
        );

        verifyNoInteractions(roundWinnerDeterminationService);
        verifyNoInteractions(potRepository);
        verify(roundRepository, never()).save(any());
    }
}