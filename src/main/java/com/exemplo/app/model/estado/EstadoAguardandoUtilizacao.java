package com.exemplo.app.model.estado;

import com.exemplo.app.exception.RegraNegocioException;
import com.exemplo.app.model.StatusResgate;
import com.exemplo.app.model.TrocaVantagem;

import java.time.LocalDateTime;

public class EstadoAguardandoUtilizacao implements EstadoResgate {

    @Override
    public void confirmar(TrocaVantagem troca, LocalDateTime agora) {
        if (troca.vencidoEm(agora)) {
            throw new RegraNegocioException("resgate", "O prazo de validade deste cupom terminou");
        }
        troca.encerrar(StatusResgate.CONFIRMADO, agora);
    }

    @Override
    public void cancelar(TrocaVantagem troca, LocalDateTime agora) {
        // cupom vencido não devolve moedas, mesmo antes de a tarefa agendada marcá-lo como expirado
        if (troca.vencidoEm(agora)) {
            throw new RegraNegocioException("resgate", "O prazo de validade deste cupom terminou");
        }
        troca.encerrar(StatusResgate.CANCELADO, agora);
    }

    @Override
    public void expirar(TrocaVantagem troca, LocalDateTime agora) {
        if (!troca.vencidoEm(agora)) {
            throw new RegraNegocioException("resgate", "O cupom ainda está dentro do prazo");
        }
        troca.encerrar(StatusResgate.EXPIRADO, agora);
    }
}
