package com.exemplo.app.config;

/**
 * Singleton (GoF) com as configurações globais. É a única cópia em memória; a fonte persistente
 * é a tabela parametro_configuracao. Só o ConfiguracaoService deve chamar atualizar().
 */
public final class ConfiguracaoSistema {

    /** Conjunto trocado de uma vez só: quem lê vê o antes ou o depois, nunca uma mistura. */
    public record Valores(int moedasPorSemestre, int validadeCupomDias, int limitePorEnvio) {
    }

    private static final ConfiguracaoSistema INSTANCIA = new ConfiguracaoSistema();

    private volatile Valores valores = new Valores(1000, 30, 1000);

    private ConfiguracaoSistema() {
    }

    public static ConfiguracaoSistema getInstance() {
        return INSTANCIA;
    }

    public Valores getValores() {
        return valores;
    }

    public int getMoedasPorSemestre() {
        return valores.moedasPorSemestre();
    }

    public int getValidadeCupomDias() {
        return valores.validadeCupomDias();
    }

    public int getLimitePorEnvio() {
        return valores.limitePorEnvio();
    }

    public void atualizar(Valores novos) {
        this.valores = novos;
    }
}
