package com.safedata.sdr.solicitudes.model.solicitudes;

public record ArchivoFila(
        String claveArchivo,
        String area,
        String centroCostos,
        String empresa,
        String statusArchivo,
        String referencia,
        String descripcion,

        // ---- Campos extra para el desplegable (+) ----
        String tipoArchivo,
        String subarea,
        String documento,
        String ubicacion,
        String numero,
        String fechaInicial,
        String fechaDestruccion,
        String libre1,
        String libre2,
        String libre3,
        String descripcionGeneral,
        String listadoContenidos
) {}
