package com.project.riverbed.domain.round.lifecycle;

import com.project.riverbed.domain.card.entitys.Card;
import com.project.riverbed.domain.round.exceptions.PlayerNotInRoundException;
import com.project.riverbed.domain.round.lifecycle.exceptions.InvalidRoundStateException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;


public final class RoundLifecycle {

    public static final int MAX_COMMUNITY_CARDS = 5;

    private final UUID roundId;
    private final List<UUID> players;
    private final CommunityCardDealer dealer;
    private final StageCompletionPolicy completionPolicy;

    private final Set<UUID> foldedPlayers = new LinkedHashSet<>();
    private final Set<UUID> playersWhoActed = new LinkedHashSet<>();
    private final List<Card> communityCards = new ArrayList<>();

    private RoundState state;
    private boolean decidedByFold = false;

    public RoundLifecycle(
            UUID roundId,
            List<UUID> players,
            CommunityCardDealer dealer,
            StageCompletionPolicy completionPolicy
    ) {
        this.roundId = Objects.requireNonNull(roundId, "A rodada é obrigatória.");
        this.dealer = Objects.requireNonNull(dealer, "O distribuidor de cartas é obrigatório.");
        this.completionPolicy = Objects.requireNonNull(
                completionPolicy, "A política de encerramento de etapa é obrigatória."
        );

        Objects.requireNonNull(players, "Os jogadores são obrigatórios.");
        if (players.size() < 2) {
            throw new IllegalArgumentException("A rodada precisa de ao menos dois jogadores.");
        }
        Set<UUID> unique = new LinkedHashSet<>();
        for (UUID playerId : players) {
            Objects.requireNonNull(playerId, "O identificador do jogador não pode ser nulo.");
            if (!unique.add(playerId)) {
                throw new IllegalArgumentException("Jogador duplicado na rodada: " + playerId);
            }
        }
        this.players = List.copyOf(players);

        this.state = new PreFlopState();
        this.state.enter(this);
    }

    /**
     * Registra que o jogador concluiu sua ação na etapa atual. Se com isso todos os jogadores
     * ativos tiverem concluído, a rodada avança automaticamente (CA09).
     */
    public synchronized void playerActed(UUID playerId) {
        requireAcceptingActions();
        requireActivePlayer(playerId);

        if (!playersWhoActed.add(playerId)) {
            throw new InvalidRoundStateException(
                    "O jogador " + playerId + " já concluiu suas ações na etapa " + state.phase() + "."
            );
        }
        advanceWhileStageComplete();
    }

    /**
     * Registra a desistência (Fold). O jogador deixa de ser considerado na conclusão das etapas.
     */
    public synchronized void playerFolded(UUID playerId) {
        requireAcceptingActions();
        requireActivePlayer(playerId);

        foldedPlayers.add(playerId);
        playersWhoActed.remove(playerId);

        if (getActivePlayers().size() <= 1) {
            decidedByFold = true;
            transitionTo(new ShowdownState());
            return;
        }
        advanceWhileStageComplete();
    }

    /** Registra um Fold originado pelo serviço de apostas, sem decidir a etapa por ações isoladas. */
    public synchronized void recordBettingFold(UUID playerId) {
        requireAcceptingActions();
        requireActivePlayer(playerId);
        foldedPlayers.add(playerId);
        playersWhoActed.remove(playerId);
        if (getActivePlayers().size() <= 1) {
            decidedByFold = true;
            transitionTo(new ShowdownState());
        }
    }

    /** Avança uma fase somente quando o BettingService informa que o ciclo de apostas terminou. */
    public synchronized void advanceAfterBettingStage() {
        requireAcceptingActions();
        transitionTo(state.next());
    }

    /** Executa o board restante quando não há mais apostas possíveis (por exemplo, All-in). */
    public synchronized void runOutBoard() {
        requireAcceptingActions();
        while (state.phase() != RoundPhase.SHOWDOWN) {
            transitionTo(state.next());
        }
    }

    /**
     * Avança explicitamente para a próxima fase. Só é permitido com a etapa concluída (CA07, CA11).
     */
    public synchronized void advance() {
        requireAcceptingActions();
        if (!completionPolicy.isStageComplete(this)) {
            throw new InvalidRoundStateException(
                    "A etapa " + state.phase() + " ainda possui jogadores com ação pendente."
            );
        }
        transitionTo(state.next());
    }

    private void advanceWhileStageComplete() {
        while (state.acceptsPlayerActions() && completionPolicy.isStageComplete(this)) {
            transitionTo(state.next());
        }
    }

    private void transitionTo(RoundState next) {
        RoundState previous = this.state;
        Set<UUID> previousActed = new LinkedHashSet<>(playersWhoActed);

        this.state = next;
        this.playersWhoActed.clear();
        try {
            next.enter(this);
        } catch (RuntimeException e) {
            // Mantém a rodada consistente se a distribuição falhar.
            this.state = previous;
            this.playersWhoActed.addAll(previousActed);
            throw e;
        }
    }

    /**
     * Distribui as cartas comunitárias da fase atual (RF04–RF06, RF11, CA03–CA05, CA11).
     */
    void dealCommunityCards(int quantity) {
        if (communityCards.size() + quantity > MAX_COMMUNITY_CARDS) {
            throw new InvalidRoundStateException(
                    "Não é possível distribuir mais de " + MAX_COMMUNITY_CARDS + " cartas comunitárias."
            );
        }
        if (communityCards.size() + quantity != state.phase().communityCardsOnTable()) {
            throw new InvalidRoundStateException(
                    "Distribuição de cartas comunitárias inválida para a fase " + state.phase()
                            + " (já na mesa: " + communityCards.size() + ")."
            );
        }

        List<Card> dealt = dealer.deal(roundId, quantity);
        if (dealt == null || dealt.size() != quantity) {
            throw new IllegalStateException(
                    "O baralho deveria fornecer exatamente " + quantity + " cartas comunitárias."
            );
        }

        Set<String> onTable = new LinkedHashSet<>();
        communityCards.forEach(card -> onTable.add(keyOf(card)));
        for (Card card : dealt) {
            if (card == null || !onTable.add(keyOf(card))) {
                throw new IllegalStateException("Carta comunitária inválida ou duplicada na mesa.");
            }
        }
        communityCards.addAll(dealt);
    }

    private static String keyOf(Card card) {
        return card.getSuit() + "_" + card.getRank();
    }

    private void requireAcceptingActions() {
        if (!state.acceptsPlayerActions()) {
            throw new InvalidRoundStateException(
                    "A rodada está na fase " + state.phase() + " e não aceita ações de apostas."
            );
        }
    }

    private void requireActivePlayer(UUID playerId) {
        Objects.requireNonNull(playerId, "O jogador é obrigatório.");
        if (!players.contains(playerId)) {
            throw new PlayerNotInRoundException(playerId, roundId);
        }
        if (foldedPlayers.contains(playerId)) {
            throw new InvalidRoundStateException("O jogador " + playerId + " já desistiu da rodada.");
        }
    }

    public synchronized UUID getRoundId() {
        return roundId;
    }

    public synchronized RoundPhase getPhase() {
        return state.phase();
    }

    public synchronized List<Card> getCommunityCards() {
        return List.copyOf(communityCards);
    }

    /** Jogadores que ainda não desistiram, na ordem de participação (RF12). */
    public synchronized List<UUID> getActivePlayers() {
        return players.stream().filter(id -> !foldedPlayers.contains(id)).toList();
    }

    public synchronized List<UUID> getFoldedPlayers() {
        return List.copyOf(foldedPlayers);
    }

    /** Jogadores ativos que ainda não concluíram suas ações na etapa atual. */
    public synchronized List<UUID> getPendingPlayers() {
        if (!state.acceptsPlayerActions()) {
            return List.of();
        }
        return getActivePlayers().stream()
                .filter(id -> !playersWhoActed.contains(id))
                .toList();
    }

    public synchronized List<UUID> getPlayersWhoActed() {
        return List.copyOf(playersWhoActed);
    }

    public synchronized boolean isAwaitingWinnerVerification() {
        return state.phase() == RoundPhase.SHOWDOWN;
    }

    public synchronized boolean isDecidedByFold() {
        return decidedByFold;
    }

    public synchronized RoundLifecycleSnapshot snapshot() {
        return new RoundLifecycleSnapshot(
                roundId,
                state.phase(),
                List.copyOf(communityCards),
                getActivePlayers(),
                List.copyOf(foldedPlayers),
                getPendingPlayers(),
                isAwaitingWinnerVerification(),
                decidedByFold
        );
    }
}
