package com.exemplo.app.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum StatusOperacao {

    PENDENTE("Pendente"),
    EFETIVADA("Efetivada"),
    CANCELADA("Cancelada"),
    EXPIRADA("Expirada"),
    ESTORNADA("Estornada");

    private final String descricao;
}
