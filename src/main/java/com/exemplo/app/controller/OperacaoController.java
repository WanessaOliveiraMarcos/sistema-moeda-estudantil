package com.exemplo.app.controller;

import com.exemplo.app.command.OperacaoInvoker;
import com.exemplo.app.exception.RegraNegocioException;
import com.exemplo.app.model.RegistroOperacao;
import com.exemplo.app.security.UsuarioLogado;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequiredArgsConstructor
public class OperacaoController {

    private final OperacaoInvoker invoker;

    @GetMapping("/operacoes")
    public String listar(Model model) {
        List<RegistroOperacao> operacoes = invoker.listar();
        model.addAttribute("operacoes", operacoes);
        model.addAttribute("estornaveis", operacoes.stream().filter(OperacaoInvoker::podeEstornar)
                .map(RegistroOperacao::getId).collect(Collectors.toSet()));
        return "operacoes";
    }

    @PostMapping("/operacoes/{id}/estornar")
    public String estornar(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado admin,
                           RedirectAttributes redirect) {
        try {
            invoker.estornar(id, admin.getId());
            redirect.addFlashAttribute("mensagem", "Operação #" + id + " estornada");
        } catch (RegraNegocioException e) {
            redirect.addFlashAttribute("erro", e.getMessage());
        }
        return "redirect:/operacoes";
    }

    /** Aluno cancela um resgate ainda não utilizado e recebe as moedas de volta. */
    @PostMapping("/resgates/{trocaId}/cancelar")
    public String cancelar(@PathVariable Long trocaId, @AuthenticationPrincipal UsuarioLogado aluno,
                           RedirectAttributes redirect) {
        try {
            invoker.cancelarResgate(trocaId, aluno.getId());
            redirect.addFlashAttribute("mensagem", "Resgate cancelado. As moedas voltaram para o seu saldo.");
        } catch (RegraNegocioException e) {
            redirect.addFlashAttribute("erro", e.getMessage());
        }
        return "redirect:/extrato";
    }
}
