package com.exemplo.app.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ExpiracaoResgateJob {

    private final ResgateService resgateService;

    @Scheduled(initialDelayString = "${app.resgate.expiracao-ms:3600000}",
            fixedDelayString = "${app.resgate.expiracao-ms:3600000}")
    public void executar() {
        resgateService.expirarVencidos();
    }
}
