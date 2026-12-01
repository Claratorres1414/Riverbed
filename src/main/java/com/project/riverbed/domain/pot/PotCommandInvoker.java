package com.project.riverbed.domain.pot;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * Invoker: executa os commands como uma unidade. Se algum falhar, desfaz os já executados
 * em ordem inversa, preservando a consistência entre pote e carteiras (CA11).
 */
public final class PotCommandInvoker {

    public void execute(List<? extends PotCommand> commands) {
        Deque<PotCommand> started = new ArrayDeque<>();
        try {
            for (PotCommand command : commands) {
                started.push(command);
                command.execute();
            }
        } catch (RuntimeException e) {
            while (!started.isEmpty()) {
                started.pop().undo();
            }
            throw e;
        }
    }
}
