package com.exemplo.app.repository;

import com.exemplo.app.model.RegistroOperacao;
import com.exemplo.app.model.TipoOperacao;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface RegistroOperacaoRepository extends JpaRepository<RegistroOperacao, Long> {

    List<RegistroOperacao> findAllByOrderByDataHoraDescIdDesc();

    Optional<RegistroOperacao> findByTipoAndReferenciaId(TipoOperacao tipo, Long referenciaId);

    // trava a linha: o mesmo registro não é estornado duas vezes
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RegistroOperacao r where r.id = :id")
    Optional<RegistroOperacao> buscarParaAtualizar(Long id);

    @Query("select r from RegistroOperacao r where r.tipo = :tipo and r.original.tipo = :tipoOriginal")
    List<RegistroOperacao> buscarEstornos(TipoOperacao tipo, TipoOperacao tipoOriginal);
}
