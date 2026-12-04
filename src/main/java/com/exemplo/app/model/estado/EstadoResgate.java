package com.exemplo.app.model.estado;

import com.exemplo.app.model.TrocaVantagem;

import java.time.LocalDateTime;

/** State (GoF): por padrão todo evento é recusado; cada estado sobrescreve só o que permite. */
public interface EstadoResgate {

    default void gerarCupom(TrocaVantagem troca, int validadeDias, LocalDateTime agora) {
        throw new TransicaoInvalidaException("gerar o cupom", troca);
    }

    default void confirmar(TrocaVantagem troca, LocalDateTime agora) {
        throw new TransicaoInvalidaException("confirmar", troca);
    }

    default void cancelar(TrocaVantagem troca, LocalDateTime agora) {
        throw new TransicaoInvalidaException("cancelar", troca);
    }

    default void expirar(TrocaVantagem troca, LocalDateTime agora) {
        throw new TransicaoInvalidaException("expirar", troca);
    }
}
