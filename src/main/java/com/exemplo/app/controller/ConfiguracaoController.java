package com.exemplo.app.controller;

import com.exemplo.app.config.ConfiguracaoSistema;
import com.exemplo.app.dto.ConfiguracaoForm;
import com.exemplo.app.service.ConfiguracaoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/configuracoes")
@RequiredArgsConstructor
public class ConfiguracaoController {

    private final ConfiguracaoService configuracaoService;

    @GetMapping
    public String formulario(Model model) {
        model.addAttribute("configuracao", ConfiguracaoForm.de(ConfiguracaoSistema.getInstance().getValores()));
        return "configuracoes";
    }

    @PostMapping
    public String salvar(@Valid @ModelAttribute("configuracao") ConfiguracaoForm form, BindingResult result,
                         RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return "configuracoes";
        }
        configuracaoService.atualizar(form.paraValores());
        redirect.addFlashAttribute("mensagem", "Configurações salvas");
        return "redirect:/configuracoes";
    }
}
