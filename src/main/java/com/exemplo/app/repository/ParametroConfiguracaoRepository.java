package com.exemplo.app.repository;

import com.exemplo.app.model.ParametroConfiguracao;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParametroConfiguracaoRepository extends JpaRepository<ParametroConfiguracao, String> {
}
