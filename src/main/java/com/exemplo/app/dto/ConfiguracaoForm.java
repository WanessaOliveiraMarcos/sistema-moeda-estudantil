package com.exemplo.app.dto;

import com.exemplo.app.config.ConfiguracaoSistema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class ConfiguracaoForm {

    @NotNull(message = "Informe as moedas por semestre")
    @Positive(message = "Deve ser maior que zero")
    @Max(value = 1_000_000, message = "No máximo 1.000.000")
    private Integer moedasPorSemestre;

    @NotNull(message = "Informe a validade")
    @Positive(message = "Deve ser maior que zero")
    @Max(value = 3650, message = "No máximo 3650 dias")
    private Integer validadeCupomDias;

    @NotNull(message = "Informe o limite por envio")
    @Positive(message = "Deve ser maior que zero")
    @Max(value = 1_000_000, message = "No máximo 1.000.000")
    private Integer limitePorEnvio;

    public static ConfiguracaoForm de(ConfiguracaoSistema.Valores valores) {
        ConfiguracaoForm form = new ConfiguracaoForm();
        form.setMoedasPorSemestre(valores.moedasPorSemestre());
        form.setValidadeCupomDias(valores.validadeCupomDias());
        form.setLimitePorEnvio(valores.limitePorEnvio());
        return form;
    }

    public ConfiguracaoSistema.Valores paraValores() {
        return new ConfiguracaoSistema.Valores(moedasPorSemestre, validadeCupomDias, limitePorEnvio);
    }
}
