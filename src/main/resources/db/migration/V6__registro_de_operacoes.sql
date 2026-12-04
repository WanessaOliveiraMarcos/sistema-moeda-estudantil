CREATE TABLE registro_operacao (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    tipo           VARCHAR(30)  NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    solicitante_id BIGINT       NOT NULL,
    referencia_id  BIGINT       NOT NULL,
    valor          INT          NOT NULL,
    descricao      VARCHAR(255) NOT NULL,
    data_hora      DATETIME(6)  NOT NULL,
    original_id    BIGINT,
    PRIMARY KEY (id),
    -- no máximo um estorno por operação original
    CONSTRAINT uk_registro_original UNIQUE (original_id),
    CONSTRAINT fk_registro_solicitante FOREIGN KEY (solicitante_id) REFERENCES usuario (id),
    CONSTRAINT fk_registro_original FOREIGN KEY (original_id) REFERENCES registro_operacao (id)
);

-- operações feitas antes do histórico existir, para poderem ser consultadas, canceladas e estornadas
INSERT INTO registro_operacao (tipo, status, solicitante_id, referencia_id, valor, descricao, data_hora)
SELECT 'ENVIO_MOEDAS', 'EFETIVADA', t.professor_id, t.id, t.valor, LEFT(CONCAT('Moedas para ', a.nome), 255), t.data_hora
FROM transacao_moedas t JOIN aluno a ON a.id = t.aluno_id;

INSERT INTO registro_operacao (tipo, status, solicitante_id, referencia_id, valor, descricao, data_hora)
SELECT 'RESGATE_VANTAGEM', 'PENDENTE', t.aluno_id, t.id, t.valor, v.nome, t.data_hora
FROM troca_vantagem t JOIN vantagem v ON v.id = t.vantagem_id;
