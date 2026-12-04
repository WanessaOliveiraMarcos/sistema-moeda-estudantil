package com.exemplo.app.command;

import com.exemplo.app.model.StatusOperacao;
import com.exemplo.app.model.TipoOperacao;
import com.exemplo.app.model.TrocaVantagem;
import com.exemplo.app.service.ResgateService;

public class ResgatarVantagemCommand implements Operacao<TrocaVantagem> {

    private final ResgateService resgateService;
    private final Long alunoId;
    private final Long vantagemId;
    private TrocaVantagem troca;
    private Long trocaId;

    public ResgatarVantagemCommand(ResgateService resgateService, Long alunoId, Long vantagemId) {
        this.resgateService = resgateService;
        this.alunoId = alunoId;
        this.vantagemId = vantagemId;
    }

    /** Recria o comando de um resgate já registrado, para compensá-lo. */
    public static ResgatarVantagemCommand registrado(ResgateService resgateService, Long trocaId) {
        ResgatarVantagemCommand comando = new ResgatarVantagemCommand(resgateService, null, null);
        comando.trocaId = trocaId;
        return comando;
    }

    @Override
    public TrocaVantagem executar() {
        troca = resgateService.resgatar(alunoId, vantagemId);
        trocaId = troca.getId();
        return troca;
    }

    @Override
    public void compensar() {
        // o State recusa se o cupom já foi usado, cancelado ou expirou
        resgateService.cancelar(trocaId);
    }

    @Override
    public TipoOperacao tipo() {
        return TipoOperacao.RESGATE_VANTAGEM;
    }

    @Override
    public StatusOperacao statusAposExecucao() {
        // só é efetivado quando a empresa confirma o uso
        return StatusOperacao.PENDENTE;
    }

    @Override
    public Long referenciaId() {
        return trocaId;
    }

    @Override
    public int valor() {
        return troca.getValor();
    }

    @Override
    public String descricao() {
        return troca.getVantagem().getNome();
    }
}
