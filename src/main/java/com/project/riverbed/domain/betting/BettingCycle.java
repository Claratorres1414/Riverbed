package com.project.riverbed.domain.betting;

import com.project.riverbed.domain.betting.exceptions.InvalidBettingActionException;
import com.project.riverbed.domain.betting.exceptions.NotPlayersTurnException;
import com.project.riverbed.domain.pot.ContributeToPotCommand;
import com.project.riverbed.domain.pot.Pot;
import com.project.riverbed.domain.pot.PotCommandInvoker;
import com.project.riverbed.domain.pot.PotStatus;
import com.project.riverbed.domain.wallet.InsufficientFundsException;
import com.project.riverbed.domain.wallet.TableWallets;

import java.util.*;

/**
 * Gerencia o ciclo de apostas de uma única etapa (PRE_FLOP, FLOP, TURN ou RIVER) do Texas Hold'em,
 * controlando jogador ativo, ordem cíclica, referência ao iniciador do ciclo, regras de ações,
 * Fold, All-in e integração com carteiras e pote.
 */
public final class BettingCycle {

    private static final class PlayerState {
        private final UUID playerId;
        private PlayerBettingStatus status;
        private long stageBet;
        private boolean pendingAction;

        private PlayerState(UUID playerId, PlayerBettingStatus status) {
            this.playerId = playerId;
            this.status = status;
            this.stageBet = 0L;
            this.pendingAction = (status == PlayerBettingStatus.ATIVO);
        }
    }

    private final UUID roundId;
    private final BettingStage stage;
    private final CircularPlayerOrder playerOrder;
    private final TableWallets wallets;
    private final Pot pot;
    private final PotCommandInvoker potCommandInvoker;
    private final Map<UUID, PlayerState> playerStates = new LinkedHashMap<>();
    private final List<BettingActionRecord> actions = new ArrayList<>();

    private UUID activePlayerId;
    private UUID cycleStarterPlayerId;
    private boolean returnedToCycleStarter = false;
    private long highestBet = 0L;
    private BettingStageStatus status;

    public BettingCycle(
            UUID roundId,
            BettingStage stage,
            List<UUID> playerOrder,
            UUID startingPlayerId,
            TableWallets wallets,
            Pot pot
    ) {
        this(roundId, stage, playerOrder, startingPlayerId, wallets, pot, Map.of());
    }

    public BettingCycle(
            UUID roundId,
            BettingStage stage,
            List<UUID> playerOrder,
            UUID startingPlayerId,
            TableWallets wallets,
            Pot pot,
            Map<UUID, PlayerBettingStatus> initialStatuses
    ) {
        this.roundId = Objects.requireNonNull(roundId, "A rodada é obrigatória.");
        this.stage = Objects.requireNonNull(stage, "A etapa de apostas é obrigatória.");
        this.playerOrder = new CircularPlayerOrder(playerOrder);
        this.wallets = Objects.requireNonNull(wallets, "As carteiras da mesa são obrigatórias.");
        this.pot = Objects.requireNonNull(pot, "O pote é obrigatório.");
        this.potCommandInvoker = new PotCommandInvoker();

        if (!wallets.isInitialized()) {
            throw new IllegalStateException("As carteiras da mesa precisam estar inicializadas.");
        }
        if (!roundId.equals(pot.getRoundId())) {
            throw new IllegalArgumentException("O pote informado pertence a outra rodada.");
        }
        if (pot.getStatus() != PotStatus.ABERTO) {
            throw new IllegalStateException("O pote precisa estar aberto para receber apostas.");
        }

        Objects.requireNonNull(startingPlayerId, "O jogador inicial do ciclo é obrigatório.");
        Objects.requireNonNull(initialStatuses, "Os estados iniciais não podem ser nulos.");

        for (UUID playerId : this.playerOrder.asList()) {
            long balance = wallets.balanceOf(playerId);
            PlayerBettingStatus initialStatus = initialStatuses.getOrDefault(playerId, PlayerBettingStatus.ATIVO);
            if (initialStatus == PlayerBettingStatus.ATIVO && balance == 0L) {
                initialStatus = PlayerBettingStatus.ALL_IN;
            }
            playerStates.put(playerId, new PlayerState(playerId, initialStatus));
        }

        if (countRemainingPlayers() <= 1 || countActivePlayers() < 2) {
            // Sem ao menos 2 jogadores ativos com fichas disponíveis, não há ações de apostas possíveis nesta etapa.
            for (PlayerState state : playerStates.values()) {
                state.pendingAction = false;
            }
            this.status = BettingStageStatus.ENCERRADA;
            this.activePlayerId = null;
            this.cycleStarterPlayerId = null;
        } else {
            UUID starter = this.playerOrder.firstEligibleFrom(startingPlayerId, this::isActive)
                    .orElseThrow(() -> new IllegalStateException("Nenhum jogador ativo elegível encontrado."));
            this.cycleStarterPlayerId = starter;
            this.activePlayerId = starter;
            this.status = BettingStageStatus.EM_ANDAMENTO;
        }
    }

    public BettingActionRecord check(UUID playerId) {
        return executeAction(playerId, BettingActionType.CHECK, 0L);
    }

    public BettingActionRecord bet(UUID playerId, long amount) {
        return executeAction(playerId, BettingActionType.BET, amount);
    }

    public BettingActionRecord call(UUID playerId) {
        return executeAction(playerId, BettingActionType.CALL, 0L);
    }

    public BettingActionRecord raiseTo(UUID playerId, long targetBetAmount) {
        return executeAction(playerId, BettingActionType.RAISE, targetBetAmount);
    }

    public BettingActionRecord fold(UUID playerId) {
        return executeAction(playerId, BettingActionType.FOLD, 0L);
    }

    public BettingActionRecord allIn(UUID playerId) {
        return executeAction(playerId, BettingActionType.ALL_IN, 0L);
    }

    /**
     * Executa uma ação de aposta para o jogador ativo atual (RF04, RF05, CA01).
     * Em BET, amount representa o valor apostado; em RAISE, amount representa o novo valor total da aposta na etapa.
     */
    public BettingActionRecord executeAction(UUID playerId, BettingActionType actionType, long amount) {
        Objects.requireNonNull(playerId, "O jogador é obrigatório.");
        Objects.requireNonNull(actionType, "O tipo da ação é obrigatório.");

        PlayerState state = validateTurn(playerId);
        long amountPaid = switch (actionType) {
            case CHECK -> handleCheck(state);
            case BET -> handleBet(state, amount);
            case CALL -> handleCall(state);
            case RAISE -> handleRaise(state, amount);
            case FOLD -> handleFold(state);
            case ALL_IN -> handleAllIn(state);
        };

        BettingActionRecord record = new BettingActionRecord(
                actions.size() + 1,
                playerId,
                stage,
                actionType,
                amountPaid,
                state.stageBet,
                pot.getTotal()
        );
        actions.add(record);

        advanceAfterAction(playerId);
        return record;
    }

    private PlayerState validateTurn(UUID playerId) {
        if (status == BettingStageStatus.ENCERRADA) {
            throw new InvalidBettingActionException("A etapa de apostas já foi encerrada.");
        }
        if (!playerOrder.contains(playerId)) {
            throw new InvalidBettingActionException("Jogador não participa desta rodada: " + playerId);
        }
        if (!playerId.equals(activePlayerId)) {
            throw new NotPlayersTurnException(playerId, activePlayerId);
        }
        PlayerState state = playerStates.get(playerId);
        if (state.status != PlayerBettingStatus.ATIVO) {
            throw new InvalidBettingActionException("Jogador não está ativo para realizar ações: " + state.status);
        }
        return state;
    }

    private long handleCheck(PlayerState state) {
        if (state.stageBet < highestBet) {
            throw new InvalidBettingActionException(
                    "Não é possível dar Check havendo aposta maior a igualar (" + (highestBet - state.stageBet) + ")."
            );
        }
        state.pendingAction = false;
        return 0L;
    }

    private long handleBet(PlayerState state, long amount) {
        if (highestBet > 0L) {
            throw new InvalidBettingActionException(
                    "Já existe aposta em aberto nesta etapa; utilize Call, Raise, All-in ou Fold."
            );
        }
        if (amount <= 0L) {
            throw new InvalidBettingActionException("O valor do Bet deve ser maior que zero.");
        }

        applyContribution(state, amount);
        state.pendingAction = false;
        reopenCycleOnBetIncrease(state.playerId, state.stageBet);
        return amount;
    }

    private long handleCall(PlayerState state) {
        long toCall = highestBet - state.stageBet;
        if (toCall <= 0L) {
            throw new InvalidBettingActionException("Não há valor pendente para Call; utilize Check ou Bet.");
        }

        applyContribution(state, toCall);
        state.pendingAction = false;
        return toCall;
    }

    private long handleRaise(PlayerState state, long targetBetAmount) {
        if (highestBet == 0L) {
            throw new InvalidBettingActionException("Não há aposta em aberto para aumentar; utilize Bet.");
        }
        if (targetBetAmount <= highestBet) {
            throw new InvalidBettingActionException(
                    "O valor de Raise (" + targetBetAmount + ") deve ser maior que a aposta atual (" + highestBet + ")."
            );
        }

        long amountToPay = targetBetAmount - state.stageBet;
        applyContribution(state, amountToPay);
        state.pendingAction = false;
        reopenCycleOnBetIncrease(state.playerId, state.stageBet);
        return amountToPay;
    }

    private long handleFold(PlayerState state) {
        state.status = PlayerBettingStatus.FOLDED;
        state.pendingAction = false;
        pot.fold(state.playerId);
        return 0L;
    }

    private long handleAllIn(PlayerState state) {
        long balance = wallets.balanceOf(state.playerId);
        if (balance <= 0L) {
            throw new InsufficientFundsException(state.playerId, 1L, balance);
        }

        applyContribution(state, balance);
        state.status = PlayerBettingStatus.ALL_IN;
        state.pendingAction = false;

        if (state.stageBet > highestBet) {
            reopenCycleOnBetIncrease(state.playerId, state.stageBet);
        }
        return balance;
    }

    private void applyContribution(PlayerState state, long amountToPay) {
        long balance = wallets.balanceOf(state.playerId);
        if (amountToPay > balance) {
            throw new InsufficientFundsException(state.playerId, amountToPay, balance);
        }

        potCommandInvoker.execute(List.of(
                new ContributeToPotCommand(pot, wallets, state.playerId, amountToPay)
        ));
        state.stageBet += amountToPay;

        if (wallets.balanceOf(state.playerId) == 0L) {
            state.status = PlayerBettingStatus.ALL_IN;
        }
    }

    private void reopenCycleOnBetIncrease(UUID raiserId, long newHighestBet) {
        highestBet = newHighestBet;

        for (UUID candidateId : playerOrder.asList()) {
            PlayerState candidate = playerStates.get(candidateId);
            if (!candidateId.equals(raiserId) && candidate.status == PlayerBettingStatus.ATIVO) {
                candidate.pendingAction = true;
            }
        }

        // Mantém referência ao iniciador do novo ciclo; se foi All-in, referencia o próximo ativo a responder.
        if (isActive(raiserId)) {
            cycleStarterPlayerId = raiserId;
        } else {
            cycleStarterPlayerId = playerOrder.nextAfter(raiserId, this::isActive).orElse(null);
        }
    }

    private void advanceAfterAction(UUID actingPlayerId) {
        if (countRemainingPlayers() <= 1 || countActivePlayers() == 0) {
            closeStage(false);
            return;
        }

        // Se o iniciador do ciclo atual saiu (Fold) ou ficou sem fichas (All-in) sem aumentar,
        // transfere a âncora para o próximo jogador ativo para preservar a referência cíclica.
        if (actingPlayerId.equals(cycleStarterPlayerId) && !isActive(actingPlayerId)) {
            cycleStarterPlayerId = playerOrder.nextAfter(actingPlayerId, this::isActive).orElse(null);
        }

        if (!hasAnyPendingActivePlayer() && areAllActiveBetsEqualized()) {
            Optional<UUID> nextActive = playerOrder.nextAfter(actingPlayerId, this::isActive);
            boolean wrappedToStarter = nextActive.isPresent() && nextActive.get().equals(cycleStarterPlayerId);
            closeStage(wrappedToStarter);
            return;
        }

        Optional<UUID> nextPending = playerOrder.nextAfter(
                actingPlayerId,
                id -> isActive(id) && playerStates.get(id).pendingAction
        );
        if (nextPending.isEmpty()) {
            closeStage(true);
            return;
        }

        activePlayerId = nextPending.get();
    }

    private void closeStage(boolean returnedToStarter) {
        for (PlayerState state : playerStates.values()) {
            state.pendingAction = false;
        }
        this.returnedToCycleStarter = returnedToStarter;
        this.status = BettingStageStatus.ENCERRADA;
        this.activePlayerId = null;
    }

    private boolean isActive(UUID playerId) {
        return playerStates.get(playerId).status == PlayerBettingStatus.ATIVO;
    }

    private boolean hasAnyPendingActivePlayer() {
        return playerStates.values().stream()
                .anyMatch(s -> s.status == PlayerBettingStatus.ATIVO && s.pendingAction);
    }

    private boolean areAllActiveBetsEqualized() {
        return playerStates.values().stream()
                .filter(s -> s.status == PlayerBettingStatus.ATIVO)
                .allMatch(s -> s.stageBet == highestBet);
    }

    private long countRemainingPlayers() {
        return playerStates.values().stream()
                .filter(s -> s.status != PlayerBettingStatus.FOLDED)
                .count();
    }

    private long countActivePlayers() {
        return playerStates.values().stream()
                .filter(s -> s.status == PlayerBettingStatus.ATIVO)
                .count();
    }

    public UUID getRoundId() {
        return roundId;
    }

    public BettingStage getStage() {
        return stage;
    }

    public BettingStageStatus getStatus() {
        return status;
    }

    public boolean isFinished() {
        return status == BettingStageStatus.ENCERRADA;
    }

    public UUID getActivePlayerId() {
        return activePlayerId;
    }

    public Optional<UUID> getActivePlayer() {
        return Optional.ofNullable(activePlayerId);
    }

    public UUID getCycleStarterPlayerId() {
        return cycleStarterPlayerId;
    }

    public boolean hasReturnedToCycleStarter() {
        return returnedToCycleStarter;
    }

    public long getHighestBet() {
        return highestBet;
    }

    public long getBetOf(UUID playerId) {
        return requirePlayerState(playerId).stageBet;
    }

    public long getAmountToCall(UUID playerId) {
        PlayerState state = requirePlayerState(playerId);
        if (state.status != PlayerBettingStatus.ATIVO) {
            return 0L;
        }
        return Math.max(0L, highestBet - state.stageBet);
    }

    public PlayerBettingStatus getPlayerStatus(UUID playerId) {
        return requirePlayerState(playerId).status;
    }

    public boolean hasPendingAction(UUID playerId) {
        return requirePlayerState(playerId).pendingAction;
    }

    public List<UUID> getPlayerOrder() {
        return playerOrder.asList();
    }

    public List<BettingActionRecord> getActions() {
        return List.copyOf(actions);
    }

    /**
     * Retorna o resumo consolidado da etapa de apostas para controle do ciclo de vida da rodada (RF17).
     */
    public BettingStageResult getResult() {
        List<UUID> remaining = new ArrayList<>();
        List<UUID> active = new ArrayList<>();
        List<UUID> folded = new ArrayList<>();
        List<UUID> allIn = new ArrayList<>();
        Map<UUID, Long> stageBets = new LinkedHashMap<>();

        for (PlayerState state : playerStates.values()) {
            stageBets.put(state.playerId, state.stageBet);
            switch (state.status) {
                case ATIVO -> {
                    active.add(state.playerId);
                    remaining.add(state.playerId);
                }
                case ALL_IN -> {
                    allIn.add(state.playerId);
                    remaining.add(state.playerId);
                }
                case FOLDED -> folded.add(state.playerId);
            }
        }

        boolean decidedByFold = remaining.size() <= 1;
        boolean canContinueNextStages = !decidedByFold && active.size() >= 2;

        return new BettingStageResult(
                roundId,
                stage,
                status,
                highestBet,
                pot.getTotal(),
                List.copyOf(remaining),
                List.copyOf(active),
                List.copyOf(folded),
                List.copyOf(allIn),
                decidedByFold,
                canContinueNextStages,
                Collections.unmodifiableMap(stageBets),
                List.copyOf(actions)
        );
    }

    private PlayerState requirePlayerState(UUID playerId) {
        PlayerState state = playerStates.get(playerId);
        if (state == null) {
            throw new IllegalArgumentException("Jogador não participa desta etapa de apostas: " + playerId);
        }
        return state;
    }
}
