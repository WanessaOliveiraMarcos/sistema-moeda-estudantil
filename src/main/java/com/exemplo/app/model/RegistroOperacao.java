package com.exemplo.app.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Histórico das operações. Nunca é apagado: um estorno é um novo registro apontando para o original. */
@Entity
@Table(name = "registro_operacao")
@Getter @Setter @NoArgsConstructor
public class RegistroOperacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoOperacao tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusOperacao status;

    @ManyToOne(optional = false)
    @JoinColumn(name = "solicitante_id")
    private Usuario solicitante;

    // id da TransacaoMoedas ou da TrocaVantagem, conforme o tipo (no estorno, o mesmo do original)
    @Column(nullable = false)
    private Long referenciaId;

    @Column(nullable = false)
    private Integer valor;

    @Column(nullable = false)
    private String descricao;

    @Column(nullable = false)
    private LocalDateTime dataHora = LocalDateTime.now();

    @ManyToOne
    @JoinColumn(name = "original_id")
    private RegistroOperacao original;
}
