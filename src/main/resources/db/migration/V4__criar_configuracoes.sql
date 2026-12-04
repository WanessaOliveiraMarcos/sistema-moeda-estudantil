-- Configurações globais (chave e valor), carregadas no Singleton ConfiguracaoSistema
CREATE TABLE parametro_configuracao (
    chave VARCHAR(60) NOT NULL,
    valor INT         NOT NULL,
    PRIMARY KEY (chave),
    CONSTRAINT ck_parametro_valor CHECK (valor > 0)
);

INSERT INTO parametro_configuracao (chave, valor)
VALUES ('moedas_por_semestre', 1000), ('validade_cupom_dias', 30), ('limite_por_envio', 1000);
