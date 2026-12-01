package com.project.riverbed.domain.pot;

/**
 * Command: uma operação sobre o pote que sabe executar-se e desfazer-se.
 * undo() deve ser seguro mesmo se execute() falhou no meio do caminho.
 */
public interface PotCommand {

    void execute();

    void undo();
}
