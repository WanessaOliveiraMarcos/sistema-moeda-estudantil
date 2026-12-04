ALTER TABLE troca_vantagem
    ADD COLUMN status            VARCHAR(30) NOT NULL DEFAULT 'AGUARDANDO_UTILIZACAO',
    ADD COLUMN data_expiracao    DATETIME(6),
    ADD COLUMN data_encerramento DATETIME(6);

-- resgates anteriores nunca foram confirmados no sistema: ganham 30 dias a partir desta migração
UPDATE troca_vantagem SET data_expiracao = NOW(6) + INTERVAL 30 DAY;
