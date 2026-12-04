package com.exemplo.app.service;

import com.exemplo.app.model.StatusResgate;

/** Avisa o histórico de operações que um resgate foi confirmado ou expirou. */
public record ResgateEncerrado(Long trocaId, StatusResgate status) {
}
