package com.project.riverbed.domain.round.lifecycle;

/**
 * Strategy que decide se a etapa de apostas atual pode ser encerrada (RF08, RF10).
 *
 * <p>A implementação padrão ({@link AllActivePlayersActedPolicy}) considera apenas se todos os
 * jogadores ativos concluíram suas ações. Para integrar o mecanismo de apostas basta registrar
 * outra implementação que, além disso, verifique a igualdade dos valores apostados
 * (ex.: consultando {@code BettingService}), sem alterar {@link RoundLifecycle} nem os estados.</p>
 */
public interface StageCompletionPolicy {

    boolean isStageComplete(RoundLifecycle lifecycle);
}
