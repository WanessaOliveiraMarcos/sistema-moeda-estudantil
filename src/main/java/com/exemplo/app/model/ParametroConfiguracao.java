package com.exemplo.app.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "parametro_configuracao")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class ParametroConfiguracao {

    @Id
    @Column(length = 60)
    private String chave;

    @Column(nullable = false)
    private Integer valor;
}
