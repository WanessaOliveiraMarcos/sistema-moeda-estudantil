package com.exemplo.app.service;

import com.exemplo.app.config.ConfiguracaoSistema;
import com.exemplo.app.model.ParametroConfiguracao;
import com.exemplo.app.repository.ParametroConfiguracaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Único caminho de escrita das configurações: grava no banco e só então atualiza o Singleton. */
@Service
@RequiredArgsConstructor
public class ConfiguracaoService {

    private static final String MOEDAS = "moedas_por_semestre";
    private static final String VALIDADE = "validade_cupom_dias";
    private static final String LIMITE = "limite_por_envio";

    private final ParametroConfiguracaoRepository repository;

    public void carregar() {
        Map<String, Integer> gravados = repository.findAll().stream()
                .collect(Collectors.toMap(ParametroConfiguracao::getChave, ParametroConfiguracao::getValor));
        ConfiguracaoSistema configuracao = ConfiguracaoSistema.getInstance();
        configuracao.atualizar(new ConfiguracaoSistema.Valores(
                gravados.getOrDefault(MOEDAS, configuracao.getMoedasPorSemestre()),
                gravados.getOrDefault(VALIDADE, configuracao.getValidadeCupomDias()),
                gravados.getOrDefault(LIMITE, configuracao.getLimitePorEnvio())));
    }

    // sem @Transactional aqui: o saveAll já confirmou quando a memória é atualizada
    public synchronized void atualizar(ConfiguracaoSistema.Valores valores) {
        repository.saveAll(List.of(
                new ParametroConfiguracao(MOEDAS, valores.moedasPorSemestre()),
                new ParametroConfiguracao(VALIDADE, valores.validadeCupomDias()),
                new ParametroConfiguracao(LIMITE, valores.limitePorEnvio())));
        ConfiguracaoSistema.getInstance().atualizar(valores);
    }
}
