package com.exemplo.app.dto;

import java.time.LocalDateTime;

/**
 * Linha do extrato. valor é positivo para entradas e negativo para saídas;
 * codigo, situacao e cancelavelId só existem em trocas de vantagem.
 */
public record Movimentacao(LocalDateTime dataHora, String tipo, String descricao, String detalhe,
                           int valor, String codigo, String situacao, Long cancelavelId) {

    public Movimentacao(LocalDateTime dataHora, String tipo, String descricao, String detalhe,
                        int valor, String codigo) {
        this(dataHora, tipo, descricao, detalhe, valor, codigo, null, null);
    }
}
