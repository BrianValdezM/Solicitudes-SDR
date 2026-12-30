package com.safedata.sdr.solicitudes.repository;

import com.safedata.sdr.solicitudes.model.CestaClave;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CestaClaveRepository extends JpaRepository<CestaClave, Integer> {

    List<CestaClave> findByUsuarioIdAndIdClienteAndFechaAgregadoAfterOrderByFechaAgregadoDesc(
            Integer usuarioId, String idCliente, LocalDateTime limite);

    Optional<CestaClave> findByUsuarioIdAndIdClienteAndClaveArchivo(
            Integer usuarioId, String idCliente, String claveArchivo);

    @Modifying
    @Query("DELETE FROM CestaClave c WHERE c.fechaAgregado < :limite")
    int eliminarAnterioresA(@Param("limite") LocalDateTime limite);
}