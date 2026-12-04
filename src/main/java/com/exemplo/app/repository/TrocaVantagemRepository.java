package com.exemplo.app.repository;

import com.exemplo.app.model.StatusResgate;
import com.exemplo.app.model.TrocaVantagem;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TrocaVantagemRepository extends JpaRepository<TrocaVantagem, Long> {

    List<TrocaVantagem> findByVantagemEmpresaIdOrderByDataHoraDesc(Long empresaId);

    List<TrocaVantagem> findByAlunoIdOrderByDataHoraDesc(Long alunoId);

    boolean existsByCodigo(String codigo);

    // travam a linha: confirmação, cancelamento e expiração simultâneos não se sobrepõem
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TrocaVantagem t where t.id = :id")
    Optional<TrocaVantagem> buscarParaAtualizar(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TrocaVantagem t where t.codigo = :codigo")
    Optional<TrocaVantagem> buscarPorCodigoParaAtualizar(String codigo);

    @Query("select t.id from TrocaVantagem t where t.status = :status and t.dataExpiracao < :agora")
    List<Long> idsVencidos(StatusResgate status, LocalDateTime agora);
}
