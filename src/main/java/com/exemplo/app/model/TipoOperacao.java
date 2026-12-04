package com.exemplo.app.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TipoOperacao {

    ENVIO_MOEDAS("Envio de moedas"),
    RESGATE_VANTAGEM("Resgate de vantagem"),
    ESTORNO("Estorno");

    private final String descricao;
}
