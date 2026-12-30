package com.safedata.sdr.solicitudes.service.solicitudes;

import com.safedata.sdr.solicitudes.model.solicitudes.ArchivoFila;
import com.safedata.sdr.solicitudes.model.solicitudes.OpcionFiltro;
import com.safedata.sdr.solicitudes.repository.solicitudes.ArchivoConsultaRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class ArchivoConsultaService {

    private static final int POR_PAGINA = 50;

    private final ArchivoConsultaRepository repository;

    public ArchivoConsultaService(ArchivoConsultaRepository repository) {
        this.repository = repository;
    }

    public record Resultado(List<ArchivoFila> filas, boolean hayAnterior, boolean haySiguiente) {
        public String primera() { return filas.isEmpty() ? "" : filas.get(0).claveArchivo(); }
        public String ultima()  { return filas.isEmpty() ? "" : filas.get(filas.size() - 1).claveArchivo(); }
    }

    public record Opciones(List<OpcionFiltro> centrosCosto,
                           List<OpcionFiltro> areas,
                           List<OpcionFiltro> tiposArchivo,
                           List<OpcionFiltro> empresas) {}

    public Resultado buscar(String idCliente,
                            String clave, String texto,
                            String idCentroCosto, String idArea,
                            String tipoArchivo, String idEmpresa,
                            String despues, String antes) {

        String patronClave = clave.isBlank() ? "" : escapar(clave) + "%";
        String patronTexto = texto.isBlank() ? "" : "%" + escapar(texto) + "%";

        ArchivoConsultaRepository.Filtros filtros = new ArchivoConsultaRepository.Filtros(
                patronClave, patronTexto,
                idCentroCosto, idArea, tipoArchivo, idEmpresa);

        boolean atras = !antes.isEmpty();

        List<ArchivoFila> filas = new ArrayList<>(atras
                ? repository.anteriores(idCliente, filtros, antes, POR_PAGINA + 1)
                : repository.siguientes(idCliente, filtros, despues, POR_PAGINA + 1));

        boolean hayMas = filas.size() > POR_PAGINA;
        if (hayMas) filas.remove(POR_PAGINA);
        if (atras) Collections.reverse(filas);

        return new Resultado(filas,
                atras ? hayMas : !despues.isEmpty(),
                atras || hayMas);
    }

    public Opciones opciones(String idCliente) {
        return new Opciones(
                repository.opcionesCentrosCosto(idCliente),
                repository.opcionesAreas(idCliente),   
                repository.opcionesTiposArchivo(idCliente),
                repository.opcionesEmpresas(idCliente));
    }

    private String escapar(String texto) {
        if (texto == null) return "";
        return texto.replace("[", "[[]").replace("%", "[%]").replace("_", "[_]");
    }
}