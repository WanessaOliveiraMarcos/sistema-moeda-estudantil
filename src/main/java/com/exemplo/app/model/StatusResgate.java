package com.exemplo.app.model;

import com.exemplo.app.model.estado.*;
import lombok.Getter;

/** É o que vai para o banco; o comportamento de cada situação está no EstadoResgate correspondente. */
@Getter
public enum StatusResgate {

    SOLICITADO("Solicitado", new EstadoSolicitado()),
    AGUARDANDO_UTILIZACAO("Aguardando utilização", new EstadoAguardandoUtilizacao()),
    CONFIRMADO("Confirmado", new EstadoConfirmado()),
    CANCELADO("Cancelado", new EstadoCancelado()),
    EXPIRADO("Expirado", new EstadoExpirado());

    private final String descricao;
    private final EstadoResgate estado;

    StatusResgate(String descricao, EstadoResgate estado) {
        this.descricao = descricao;
        this.estado = estado;
    }
}
