package com.exemplo.app.command;

import com.exemplo.app.exception.RegraNegocioException;
import com.exemplo.app.model.RegistroOperacao;
import com.exemplo.app.model.StatusOperacao;
import com.exemplo.app.model.StatusResgate;
import com.exemplo.app.model.TipoOperacao;
import com.exemplo.app.repository.RegistroOperacaoRepository;
import com.exemplo.app.repository.UsuarioRepository;
import com.exemplo.app.service.MoedaService;
import com.exemplo.app.service.ResgateEncerrado;
import com.exemplo.app.service.ResgateService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Invoker: executa, registra, cancela e estorna. Operação e registro ficam na mesma transação. */
@Service
@RequiredArgsConstructor
public class OperacaoInvoker {

    private final RegistroOperacaoRepository registroRepository;
    private final UsuarioRepository usuarioRepository;
    private final MoedaService moedaService;
    private final ResgateService resgateService;

    @Transactional
    public <R> R executar(Operacao<R> operacao, Long solicitanteId) {
        R resultado = operacao.executar();
        RegistroOperacao registro = new RegistroOperacao();
        registro.setTipo(operacao.tipo());
        registro.setStatus(operacao.statusAposExecucao());
        registro.setSolicitante(usuarioRepository.getReferenceById(solicitanteId));
        registro.setReferenciaId(operacao.referenciaId());
        registro.setValor(operacao.valor());
        registro.setDescricao(operacao.descricao());
        registroRepository.save(registro);
        return resultado;
    }

    /** O próprio solicitante cancela um resgate que ainda não foi efetivado. */
    @Transactional
    public void cancelarResgate(Long trocaId, Long solicitanteId) {
        Long registroId = registroRepository.findByTipoAndReferenciaId(TipoOperacao.RESGATE_VANTAGEM, trocaId)
                .filter(r -> r.getSolicitante().getId().equals(solicitanteId))
                .map(RegistroOperacao::getId)
                .orElseThrow(() -> new RegraNegocioException("resgate", "Resgate não encontrado"));
        RegistroOperacao registro = registroRepository.buscarParaAtualizar(registroId).orElseThrow();
        comandoDe(registro).compensar();
        registro.setStatus(StatusOperacao.CANCELADA);
    }

    /** Estorno administrativo: mantém o original e cria um registro compensatório ligado a ele. */
    @Transactional
    public void estornar(Long registroId, Long administradorId) {
        RegistroOperacao original = registroRepository.buscarParaAtualizar(registroId)
                .orElseThrow(() -> new RegraNegocioException("operacao", "Operação não encontrada"));
        if (!podeEstornar(original)) {
            throw new RegraNegocioException("operacao", "Esta operação não pode ser estornada");
        }
        comandoDe(original).compensar();

        RegistroOperacao estorno = new RegistroOperacao();
        estorno.setTipo(TipoOperacao.ESTORNO);
        estorno.setStatus(StatusOperacao.EFETIVADA);
        estorno.setSolicitante(usuarioRepository.getReferenceById(administradorId));
        estorno.setReferenciaId(original.getReferenciaId());
        estorno.setValor(original.getValor());
        estorno.setDescricao("Estorno: " + original.getDescricao());
        estorno.setOriginal(original);
        registroRepository.save(estorno);
        original.setStatus(StatusOperacao.ESTORNADA);
    }

    public static boolean podeEstornar(RegistroOperacao registro) {
        return switch (registro.getTipo()) {
            case ENVIO_MOEDAS -> registro.getStatus() == StatusOperacao.EFETIVADA;
            case RESGATE_VANTAGEM -> registro.getStatus() == StatusOperacao.PENDENTE;
            case ESTORNO -> false;
        };
    }

    public List<RegistroOperacao> listar() {
        return registroRepository.findAllByOrderByDataHoraDescIdDesc();
    }

    // confirmação e expiração acontecem fora do invoker; o histórico acompanha na mesma transação
    @EventListener
    public void aoEncerrarResgate(ResgateEncerrado evento) {
        registroRepository.findByTipoAndReferenciaId(TipoOperacao.RESGATE_VANTAGEM, evento.trocaId())
                .ifPresent(r -> r.setStatus(evento.status() == StatusResgate.CONFIRMADO
                        ? StatusOperacao.EFETIVADA : StatusOperacao.EXPIRADA));
    }

    private Operacao<?> comandoDe(RegistroOperacao registro) {
        return switch (registro.getTipo()) {
            case ENVIO_MOEDAS -> EnviarMoedasCommand.registrado(moedaService, registro.getReferenciaId());
            case RESGATE_VANTAGEM -> ResgatarVantagemCommand.registrado(resgateService, registro.getReferenciaId());
            case ESTORNO -> throw new RegraNegocioException("operacao", "Um estorno não pode ser desfeito");
        };
    }
}
