package com.exemplo.app.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

// habilita @Async (e-mails em segundo plano) e @Scheduled (expiração de cupons)
@Configuration
@EnableAsync
@EnableScheduling
public class AsyncConfig {
}
