package com.safedata.sdr.solicitudes.service;

import com.safedata.sdr.solicitudes.model.CestaClave;
import com.safedata.sdr.solicitudes.repository.CestaClaveRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class CestaClaveService {

    public static final int DIAS_VIGENCIA = 2;

    private final CestaClaveRepository repository;

    public CestaClaveService(CestaClaveRepository repository) {
        this.repository = repository;
    }

    private LocalDateTime limiteVigencia() {
        return LocalDateTime.now().minusDays(DIAS_VIGENCIA);
    }

    @Transactional
    public int limpiarExpiradas() {
        return repository.eliminarAnterioresA(limiteVigencia());
    }

    @Transactional
    public void agregar(Integer usuarioId, String idCliente, String claveArchivo) {
        if (usuarioId == null || idCliente == null || idCliente.isBlank()
                || claveArchivo == null || claveArchivo.isBlank()) {
            throw new IllegalArgumentException("Datos insuficientes para agregar a la cesta.");
        }
        limpiarExpiradas();

        String cliente = idCliente.trim();
        String clave = claveArchivo.trim();

        repository.findByUsuarioIdAndIdClienteAndClaveArchivo(usuarioId, cliente, clave)
                .ifPresentOrElse(c -> {
                    c.setFechaAgregado(LocalDateTime.now()); // renueva 2 días
                    repository.save(c);
                }, () -> {
                    CestaClave nueva = new CestaClave();
                    nueva.setUsuarioId(usuarioId);
                    nueva.setIdCliente(cliente);
                    nueva.setClaveArchivo(clave);
                    nueva.setFechaAgregado(LocalDateTime.now());
                    try {
                        repository.save(nueva);
                    } catch (DataIntegrityViolationException ignored) {
                        // Otro hilo la insertó al mismo tiempo
                    }
                });
    }

    @Transactional
    public void quitar(Integer usuarioId, String idCliente, String claveArchivo) {
        if (usuarioId == null || idCliente == null || claveArchivo == null) return;
        repository.findByUsuarioIdAndIdClienteAndClaveArchivo(
                        usuarioId, idCliente.trim(), claveArchivo.trim())
                .ifPresent(repository::delete);
    }

    @Transactional
    public Set<String> clavesEnCesta(Integer usuarioId, String idCliente) {
        limpiarExpiradas();
        List<CestaClave> vigentes = repository
                .findByUsuarioIdAndIdClienteAndFechaAgregadoAfterOrderByFechaAgregadoDesc(
                        usuarioId, idCliente.trim(), limiteVigencia());
        Set<String> set = new HashSet<>();
        for (CestaClave c : vigentes) set.add(c.getClaveArchivo());
        return set;
    }

    @Transactional
    public List<CestaClave> listarVigentes(Integer usuarioId, String idCliente) {
        limpiarExpiradas();
        return repository
                .findByUsuarioIdAndIdClienteAndFechaAgregadoAfterOrderByFechaAgregadoDesc(
                        usuarioId, idCliente.trim(), limiteVigencia());
    }

    /** Limpieza automática cada hora. Requiere @EnableScheduling en la app. */
    @Scheduled(fixedDelay = 60 * 60 * 1000L, initialDelay = 60 * 1000L)
    @Transactional
    public void limpiezaProgramada() {
        limpiarExpiradas();
    }
}