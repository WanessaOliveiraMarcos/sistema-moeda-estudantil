package com.exemplo.app.command;

import com.exemplo.app.model.StatusOperacao;
import com.exemplo.app.model.TipoOperacao;

/** Command (GoF): cada operação sabe se executar e se compensar. */
public interface Operacao<R> {

    R executar();

    void compensar();

    TipoOperacao tipo();

    /** Situação do registro logo depois de executar. */
    StatusOperacao statusAposExecucao();

    // os três abaixo só valem depois de executar()
    Long referenciaId();

    int valor();

    String descricao();
}
