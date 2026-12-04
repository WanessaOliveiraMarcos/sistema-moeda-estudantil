package com.exemplo.app.command;

import com.exemplo.app.dto.EnvioMoedasForm;
import com.exemplo.app.model.StatusOperacao;
import com.exemplo.app.model.TipoOperacao;
import com.exemplo.app.model.TransacaoMoedas;
import com.exemplo.app.service.MoedaService;

public class EnviarMoedasCommand implements Operacao<TransacaoMoedas> {

    private final MoedaService moedaService;
    private final Long professorId;
    private final EnvioMoedasForm form;
    private TransacaoMoedas transacao;
    private Long transacaoId;

    public EnviarMoedasCommand(MoedaService moedaService, Long professorId, EnvioMoedasForm form) {
        this.moedaService = moedaService;
        this.professorId = professorId;
        this.form = form;
    }

    private EnviarMoedasCommand(MoedaService moedaService, Long transacaoId) {
        this(moedaService, null, null);
        this.transacaoId = transacaoId;
    }

    /** Recria o comando de um envio já registrado, para compensá-lo. */
    public static EnviarMoedasCommand registrado(MoedaService moedaService, Long transacaoId) {
        return new EnviarMoedasCommand(moedaService, transacaoId);
    }

    @Override
    public TransacaoMoedas executar() {
        transacao = moedaService.enviar(professorId, form);
        transacaoId = transacao.getId();
        return transacao;
    }

    @Override
    public void compensar() {
        moedaService.estornar(transacaoId);
    }

    @Override
    public TipoOperacao tipo() {
        return TipoOperacao.ENVIO_MOEDAS;
    }

    @Override
    public StatusOperacao statusAposExecucao() {
        return StatusOperacao.EFETIVADA;
    }

    @Override
    public Long referenciaId() {
        return transacaoId;
    }

    @Override
    public int valor() {
        return transacao.getValor();
    }

    @Override
    public String descricao() {
        return "Moedas para " + transacao.getAluno().getNome();
    }
}
