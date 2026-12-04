package com.exemplo.app.service;

import com.exemplo.app.config.ConfiguracaoSistema;
import com.exemplo.app.dto.EnvioMoedasForm;
import com.exemplo.app.email.Email;
import com.exemplo.app.exception.RegraNegocioException;
import com.exemplo.app.model.Aluno;
import com.exemplo.app.model.Professor;
import com.exemplo.app.model.SaldoMoedasProfessor;
import com.exemplo.app.model.TransacaoMoedas;
import com.exemplo.app.repository.AlunoRepository;
import com.exemplo.app.repository.SaldoMoedasProfessorRepository;
import com.exemplo.app.repository.TransacaoMoedasRepository;
import com.exemplo.app.repository.TurmaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Professor envia moedas a um aluno das suas turmas e o aluno é avisado por e-mail. */
@Service
@RequiredArgsConstructor
public class MoedaService {

    private final AlunoRepository alunoRepository;
    private final SaldoMoedasProfessorRepository saldoRepository;
    private final TransacaoMoedasRepository transacaoRepository;
    private final TurmaRepository turmaRepository;
    private final ProfessorService professorService;
    private final ApplicationEventPublisher eventos;

    @Transactional
    public TransacaoMoedas enviar(Long professorId, EnvioMoedasForm form) {
        Professor professor = professorService.buscar(professorId);
        Aluno aluno = alunoRepository.buscarParaAtualizar(form.getAlunoId())
                .orElseThrow(() -> new RegraNegocioException("alunoId", "Aluno não encontrado"));
        if (!turmaRepository.existsByProfessorIdAndAlunos_Id(professorId, aluno.getId())) {
            throw new RegraNegocioException("alunoId", "Você só pode enviar moedas a alunos das suas turmas");
        }

        int limite = ConfiguracaoSistema.getInstance().getLimitePorEnvio();
        if (form.getValor() > limite) {
            throw new RegraNegocioException("valor", "O limite é de " + limite + " moedas por envio");
        }

        professorService.saldoDoSemestre(professor);
        SaldoMoedasProfessor saldo = saldoRepository
                .buscarParaAtualizar(professorId, SaldoMoedasProfessor.semestreAtual())
                .orElseThrow();
        if (saldo.getValorFinal() < form.getValor()) {
            throw new RegraNegocioException("valor", "Saldo insuficiente: você tem " + saldo.getValorFinal() + " moedas");
        }

        saldo.setValorFinal(saldo.getValorFinal() - form.getValor());
        aluno.setSaldoMoedas(aluno.getSaldoMoedas() + form.getValor());

        TransacaoMoedas transacao = new TransacaoMoedas();
        transacao.setProfessor(professor);
        transacao.setAluno(aluno);
        transacao.setValor(form.getValor());
        transacao.setMotivo(form.getMotivo().trim());
        transacaoRepository.save(transacao);

        eventos.publishEvent(new Email(aluno.getEmail(),
                "Você recebeu " + transacao.getValor() + " moedas!",
                """
                Olá, %s!

                %s enviou %d moedas para você.

                Motivo: %s

                Seu saldo agora é de %d moedas. Use-as para trocar por vantagens no sistema.

                Sistema de Moeda Estudantil
                """.formatted(aluno.getNome(), professor.getNome(), transacao.getValor(),
                        transacao.getMotivo(), aluno.getSaldoMoedas())));
        return transacao;
    }

    /** Operação compensatória: a transação original é mantida e as moedas fazem o caminho de volta. */
    @Transactional
    public void estornar(Long transacaoId) {
        TransacaoMoedas transacao = transacaoRepository.findById(transacaoId).orElseThrow();
        Aluno aluno = alunoRepository.buscarParaAtualizar(transacao.getAluno().getId()).orElseThrow();
        if (aluno.getSaldoMoedas() < transacao.getValor()) {
            throw new RegraNegocioException("valor", "Estorno não permitido: o aluno tem só "
                    + aluno.getSaldoMoedas() + " das " + transacao.getValor() + " moedas");
        }
        Professor professor = transacao.getProfessor();
        professorService.saldoDoSemestre(professor);
        SaldoMoedasProfessor saldo = saldoRepository
                .buscarParaAtualizar(professor.getId(), SaldoMoedasProfessor.semestreAtual())
                .orElseThrow();

        aluno.setSaldoMoedas(aluno.getSaldoMoedas() - transacao.getValor());
        saldo.setValorFinal(saldo.getValorFinal() + transacao.getValor());
        // envio de semestre anterior: soma também ao inicial, para "enviadas no semestre" não ficar negativo
        if (!SaldoMoedasProfessor.semestreDe(transacao.getDataHora().toLocalDate()).equals(saldo.getSemestre())) {
            saldo.setValorInicial(saldo.getValorInicial() + transacao.getValor());
        }
    }
}
