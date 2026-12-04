package com.exemplo.app.model.estado;

import com.exemplo.app.exception.RegraNegocioException;
import com.exemplo.app.model.TrocaVantagem;

public class TransicaoInvalidaException extends RegraNegocioException {

    public TransicaoInvalidaException(String acao, TrocaVantagem troca) {
        super("resgate", "Não é possível " + acao + " um resgate na situação \""
                + troca.getStatus().getDescricao() + "\"");
    }
}
