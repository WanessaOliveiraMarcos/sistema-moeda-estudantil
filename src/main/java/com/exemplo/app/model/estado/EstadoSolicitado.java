package com.exemplo.app.model.estado;

import com.exemplo.app.model.StatusResgate;
import com.exemplo.app.model.TrocaVantagem;

import java.time.LocalDateTime;

public class EstadoSolicitado implements EstadoResgate {

    @Override
    public void gerarCupom(TrocaVantagem troca, int validadeDias, LocalDateTime agora) {
        troca.setDataExpiracao(agora.plusDays(validadeDias));
        troca.setStatus(StatusResgate.AGUARDANDO_UTILIZACAO);
    }

    @Override
    public void cancelar(TrocaVantagem troca, LocalDateTime agora) {
        troca.encerrar(StatusResgate.CANCELADO, agora);
    }
}
