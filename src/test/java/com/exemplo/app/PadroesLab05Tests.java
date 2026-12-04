package com.exemplo.app;

import com.exemplo.app.config.ConfiguracaoSistema;
import com.exemplo.app.model.*;
import com.exemplo.app.repository.*;
import com.exemplo.app.service.ResgateService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Release 3: configurações (Singleton), ciclo de vida do resgate (State) e histórico/estorno (Command). */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class PadroesLab05Tests {

    private static final String ADMIN = "admin@exemplo.com";
    private static final String ALUNO = "aluno@exemplo.com";
    private static final String EMPRESA = "empresa@exemplo.com";
    private static final String PROFESSORA = "ana.souza@exemplo.com";

    @MockitoBean
    private JavaMailSender mailSender;
    @Autowired
    private MockMvc mvc;
    @Autowired
    private UserDetailsService usuarios;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private AlunoRepository alunoRepository;
    @Autowired
    private VantagemRepository vantagemRepository;
    @Autowired
    private TrocaVantagemRepository trocaRepository;
    @Autowired
    private TransacaoMoedasRepository transacaoRepository;
    @Autowired
    private RegistroOperacaoRepository registroRepository;
    @Autowired
    private ResgateService resgateService;

    @AfterEach
    void restaurarConfiguracoes() throws Exception {
        configurar(1000, 30, 1000).andExpect(redirectedUrl("/configuracoes"));
    }

    private ResultActions como(String email, MockHttpServletRequestBuilder requisicao) throws Exception {
        return mvc.perform(requisicao.with(user(usuarios.loadUserByUsername(email))).with(csrf()));
    }

    private ResultActions configurar(int moedas, int validade, int limite) throws Exception {
        return como(ADMIN, post("/configuracoes").param("moedasPorSemestre", "" + moedas)
                .param("validadeCupomDias", "" + validade).param("limitePorEnvio", "" + limite));
    }

    private Aluno aluno() {
        return (Aluno) usuarioRepository.findByEmail(ALUNO).orElseThrow();
    }

    private TrocaVantagem resgatar() throws Exception {
        Aluno aluno = aluno();
        aluno.setSaldoMoedas(aluno.getSaldoMoedas() + 50);
        alunoRepository.save(aluno);
        Vantagem vantagem = new Vantagem();
        vantagem.setNome("Café");
        vantagem.setDescricao("Descrição");
        vantagem.setFoto("vantagens/teste.png");
        vantagem.setValor(50);
        vantagem.setEmpresa((EmpresaParceira) usuarioRepository.findByEmail(EMPRESA).orElseThrow());
        vantagemRepository.save(vantagem);
        como(ALUNO, post("/vantagens/{id}/resgatar", vantagem.getId())).andExpect(redirectedUrl("/extrato"));
        return trocaRepository.findByAlunoIdOrderByDataHoraDesc(aluno.getId()).get(0);
    }

    private TrocaVantagem recarregar(TrocaVantagem troca) {
        return trocaRepository.findById(troca.getId()).orElseThrow();
    }

    private RegistroOperacao registro(TipoOperacao tipo, Long referencia) {
        return registroRepository.findAllByOrderByDataHoraDescIdDesc().stream()
                .filter(r -> r.getTipo() == tipo && r.getReferenciaId().equals(referencia))
                .findFirst().orElseThrow();
    }

    @Test
    void configuracaoValeParaTodosOsModulos() throws Exception {
        configurar(1500, 7, 40).andExpect(redirectedUrl("/configuracoes"));
        assertThat(ConfiguracaoSistema.getInstance()).isSameAs(ConfiguracaoSistema.getInstance());
        assertThat(ConfiguracaoSistema.getInstance().getMoedasPorSemestre()).isEqualTo(1500);

        como(PROFESSORA, post("/moedas/enviar").param("alunoId", "" + aluno().getId())
                .param("valor", "41").param("motivo", "Acima do limite"))
                .andExpect(model().attributeHasFieldErrors("envio", "valor"));

        TrocaVantagem troca = resgatar();
        assertThat(troca.getDataExpiracao()).isBetween(LocalDateTime.now().plusDays(6), LocalDateTime.now().plusDays(8));

        como(ALUNO, get("/configuracoes")).andExpect(status().isForbidden());
        configurar(0, 7, 40).andExpect(model().attributeHasFieldErrors("configuracao", "moedasPorSemestre"));
    }

    @Test
    void empresaConfirmaECupomConfirmadoNaoMudaMais() throws Exception {
        TrocaVantagem troca = resgatar();
        assertThat(troca.getStatus()).isEqualTo(StatusResgate.AGUARDANDO_UTILIZACAO);
        assertThat(registro(TipoOperacao.RESGATE_VANTAGEM, troca.getId()).getStatus()).isEqualTo(StatusOperacao.PENDENTE);

        como(EMPRESA, post("/minhas-vantagens/resgates/confirmar").param("codigo", troca.getCodigo().toLowerCase()))
                .andExpect(flash().attributeExists("mensagem"));
        assertThat(recarregar(troca).getStatus()).isEqualTo(StatusResgate.CONFIRMADO);
        assertThat(registro(TipoOperacao.RESGATE_VANTAGEM, troca.getId()).getStatus()).isEqualTo(StatusOperacao.EFETIVADA);

        int saldo = aluno().getSaldoMoedas();
        como(ALUNO, post("/resgates/{id}/cancelar", troca.getId()))
                .andExpect(flash().attribute("erro", containsString("Confirmado")));
        como(EMPRESA, post("/minhas-vantagens/resgates/confirmar").param("codigo", troca.getCodigo()))
                .andExpect(flash().attributeExists("erro"));
        assertThat(aluno().getSaldoMoedas()).isEqualTo(saldo);
    }

    @Test
    void alunoCancelaResgatePendenteERecebeAsMoedas() throws Exception {
        TrocaVantagem troca = resgatar();
        int saldo = aluno().getSaldoMoedas();
        como(ALUNO, get("/extrato")).andExpect(content().string(containsString("/resgates/" + troca.getId() + "/cancelar")));
        como("aluna2@exemplo.com", post("/resgates/{id}/cancelar", troca.getId()))
                .andExpect(flash().attributeExists("erro"));

        como(ALUNO, post("/resgates/{id}/cancelar", troca.getId())).andExpect(flash().attributeExists("mensagem"));

        assertThat(aluno().getSaldoMoedas()).isEqualTo(saldo + 50);
        assertThat(recarregar(troca).getStatus()).isEqualTo(StatusResgate.CANCELADO);
        assertThat(registro(TipoOperacao.RESGATE_VANTAGEM, troca.getId()).getStatus()).isEqualTo(StatusOperacao.CANCELADA);
        como(ALUNO, get("/extrato")).andExpect(content().string(containsString("Devolução")));
    }

    @Test
    void cupomVencidoExpiraSemDevolverMoedas() throws Exception {
        TrocaVantagem troca = resgatar();
        troca.setDataExpiracao(LocalDateTime.now().minusMinutes(1));
        trocaRepository.save(troca);
        int saldo = aluno().getSaldoMoedas();

        como(EMPRESA, post("/minhas-vantagens/resgates/confirmar").param("codigo", troca.getCodigo()))
                .andExpect(flash().attributeExists("erro"));
        como(ALUNO, post("/resgates/{id}/cancelar", troca.getId())).andExpect(flash().attributeExists("erro"));
        assertThat(resgateService.expirarVencidos()).isPositive();

        assertThat(recarregar(troca).getStatus()).isEqualTo(StatusResgate.EXPIRADO);
        assertThat(registro(TipoOperacao.RESGATE_VANTAGEM, troca.getId()).getStatus()).isEqualTo(StatusOperacao.EXPIRADA);
        assertThat(aluno().getSaldoMoedas()).isEqualTo(saldo);
        assertThatThrownBy(() -> recarregar(troca).cancelar()).hasMessageContaining("Expirado");
    }

    @Test
    void adminEstornaEnvioSemApagarOOriginal() throws Exception {
        como(PROFESSORA, post("/moedas/enviar").param("alunoId", "" + aluno().getId())
                .param("valor", "30").param("motivo", "Estornar depois")).andExpect(redirectedUrl("/extrato"));
        TransacaoMoedas transacao = transacaoRepository.findByAlunoIdOrderByDataHoraDesc(aluno().getId()).get(0);
        RegistroOperacao original = registro(TipoOperacao.ENVIO_MOEDAS, transacao.getId());
        int saldo = aluno().getSaldoMoedas();

        como(PROFESSORA, post("/operacoes/{id}/estornar", original.getId())).andExpect(status().isForbidden());
        como(ADMIN, post("/operacoes/{id}/estornar", original.getId())).andExpect(flash().attributeExists("mensagem"));

        assertThat(aluno().getSaldoMoedas()).isEqualTo(saldo - 30);
        assertThat(transacaoRepository.findById(transacao.getId())).isPresent();
        assertThat(registro(TipoOperacao.ESTORNO, transacao.getId()).getOriginal().getId()).isEqualTo(original.getId());
        assertThat(registroRepository.findById(original.getId()).orElseThrow().getStatus())
                .isEqualTo(StatusOperacao.ESTORNADA);

        // não estorna duas vezes
        como(ADMIN, post("/operacoes/{id}/estornar", original.getId())).andExpect(flash().attributeExists("erro"));
        assertThat(aluno().getSaldoMoedas()).isEqualTo(saldo - 30);
        como(ADMIN, get("/operacoes")).andExpect(content().string(containsString("Estorno: Moedas para")));
        como(ALUNO, get("/extrato")).andExpect(content().string(containsString("Estorno")));
        como(PROFESSORA, get("/extrato")).andExpect(content().string(containsString("Estorno")));
    }

    @Test
    void estornoDeEnvioFalhaSeOAlunoJaGastou() throws Exception {
        como(PROFESSORA, post("/moedas/enviar").param("alunoId", "" + aluno().getId())
                .param("valor", "20").param("motivo", "Vai ser gasto")).andExpect(redirectedUrl("/extrato"));
        TransacaoMoedas transacao = transacaoRepository.findByAlunoIdOrderByDataHoraDesc(aluno().getId()).get(0);
        RegistroOperacao original = registro(TipoOperacao.ENVIO_MOEDAS, transacao.getId());
        Aluno aluno = aluno();
        aluno.setSaldoMoedas(0);
        alunoRepository.save(aluno);

        como(ADMIN, post("/operacoes/{id}/estornar", original.getId())).andExpect(flash().attributeExists("erro"));

        assertThat(registroRepository.findById(original.getId()).orElseThrow().getStatus())
                .isEqualTo(StatusOperacao.EFETIVADA);
    }

    @Test
    void adminEstornaResgatePendente() throws Exception {
        TrocaVantagem troca = resgatar();
        int saldo = aluno().getSaldoMoedas();
        RegistroOperacao original = registro(TipoOperacao.RESGATE_VANTAGEM, troca.getId());

        como(ADMIN, post("/operacoes/{id}/estornar", original.getId())).andExpect(flash().attributeExists("mensagem"));

        assertThat(aluno().getSaldoMoedas()).isEqualTo(saldo + 50);
        assertThat(recarregar(troca).getStatus()).isEqualTo(StatusResgate.CANCELADO);
        como(EMPRESA, get("/minhas-vantagens/resgates")).andExpect(content().string(containsString("Cancelado")));
    }
}
