package com.exemplo.app.service;

import com.exemplo.app.dto.Movimentacao;
import com.exemplo.app.model.RegistroOperacao;
import com.exemplo.app.model.StatusResgate;
import com.exemplo.app.model.StatusTransferencia;
import com.exemplo.app.model.TipoOperacao;
import com.exemplo.app.model.TransacaoMoedas;
import com.exemplo.app.model.TrocaVantagem;
import com.exemplo.app.repository.RegistroOperacaoRepository;
import com.exemplo.app.repository.TransacaoMoedasRepository;
import com.exemplo.app.repository.TransferenciaAlunoRepository;
import com.exemplo.app.repository.TrocaVantagemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Extratos de aluno (US15) e professor (US14), mais recentes primeiro. */
@Service
@RequiredArgsConstructor
public class ExtratoService {

    private final TransacaoMoedasRepository transacaoRepository;
    private final TrocaVantagemRepository trocaRepository;
    private final TransferenciaAlunoRepository transferenciaRepository;
    private final RegistroOperacaoRepository registroRepository;

    // moedas recebidas de professores, envios aprovados entre colegas e trocas por vantagens
    public List<Movimentacao> doAluno(Long alunoId) {
        Stream<Movimentacao> recebidas = transacaoRepository.findByAlunoIdOrderByDataHoraDesc(alunoId).stream()
                .map(t -> new Movimentacao(t.getDataHora(), "Recebido",
                        "De " + t.getProfessor().getNome(), t.getMotivo(), t.getValor(), null));
        Stream<Movimentacao> trocas = trocaRepository.findByAlunoIdOrderByDataHoraDesc(alunoId).stream()
                .map(t -> new Movimentacao(t.getDataHora(), "Troca",
                        t.getVantagem().getNome(), t.getVantagem().getEmpresa().getNome(), -t.getValor(), t.getCodigo(),
                        t.getStatus().getDescricao(), podeCancelar(t) ? t.getId() : null));
        // resgate cancelado ou estornado: o débito continua no extrato e a devolução entra como nova linha
        Stream<Movimentacao> devolucoes = trocaRepository.findByAlunoIdOrderByDataHoraDesc(alunoId).stream()
                .filter(t -> t.getStatus() == StatusResgate.CANCELADO)
                .map(t -> new Movimentacao(t.getDataEncerramento(), "Devolução",
                        t.getVantagem().getNome(), "Resgate cancelado", t.getValor(), t.getCodigo()));
        Stream<Movimentacao> estornos = estornosDeEnvio()
                .filter(e -> transacaoDe(e).getAluno().getId().equals(alunoId))
                .map(e -> new Movimentacao(e.getDataHora(), "Estorno",
                        "De " + transacaoDe(e).getProfessor().getNome(), transacaoDe(e).getMotivo(), -e.getValor(), null));
        Stream<Movimentacao> deColegas = transferenciaRepository
                .findByDestinatarioIdAndStatus(alunoId, StatusTransferencia.APROVADA).stream()
                .map(t -> new Movimentacao(t.getDecididaEm(), "Recebido de colega",
                        "De " + t.getRemetente().getNome(), t.getCriterio().getDescricao() + " · " + t.getTurma().getNome(),
                        t.getValor(), null));
        Stream<Movimentacao> paraColegas = transferenciaRepository
                .findByRemetenteIdAndStatus(alunoId, StatusTransferencia.APROVADA).stream()
                .map(t -> new Movimentacao(t.getDecididaEm(), "Enviado a colega",
                        "Para " + t.getDestinatario().getNome(), t.getCriterio().getDescricao() + " · " + t.getTurma().getNome(),
                        -t.getValor(), null));
        return Stream.of(recebidas, deColegas, paraColegas, trocas, devolucoes, estornos).flatMap(s -> s)
                .sorted(Comparator.comparing(Movimentacao::dataHora).reversed())
                .toList();
    }

    // moedas enviadas aos alunos
    public List<Movimentacao> doProfessor(Long professorId) {
        Stream<Movimentacao> enviadas = transacaoRepository.findByProfessorIdOrderByDataHoraDesc(professorId).stream()
                .map(t -> new Movimentacao(t.getDataHora(), "Enviado",
                        "Para " + t.getAluno().getNome(), t.getMotivo(), -t.getValor(), null));
        Stream<Movimentacao> estornos = estornosDeEnvio()
                .filter(e -> transacaoDe(e).getProfessor().getId().equals(professorId))
                .map(e -> new Movimentacao(e.getDataHora(), "Estorno",
                        "De " + transacaoDe(e).getAluno().getNome(), transacaoDe(e).getMotivo(), e.getValor(), null));
        return Stream.concat(enviadas, estornos)
                .sorted(Comparator.comparing(Movimentacao::dataHora).reversed())
                .toList();
    }

    private static boolean podeCancelar(TrocaVantagem troca) {
        return troca.getStatus() == StatusResgate.AGUARDANDO_UTILIZACAO && !troca.vencidoEm(LocalDateTime.now());
    }

    private Stream<RegistroOperacao> estornosDeEnvio() {
        return registroRepository.buscarEstornos(TipoOperacao.ESTORNO, TipoOperacao.ENVIO_MOEDAS).stream();
    }

    private TransacaoMoedas transacaoDe(RegistroOperacao estorno) {
        return transacaoRepository.findById(estorno.getReferenciaId()).orElseThrow();
    }
}
