package com.safedata.sdr.solicitudes.repository.solicitudes;

import com.safedata.sdr.solicitudes.model.solicitudes.ArchivoFila;
import com.safedata.sdr.solicitudes.model.solicitudes.OpcionFiltro;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Repository
public class ArchivoConsultaRepository {

    private static final Pattern ID_CLIENTE_VALIDO = Pattern.compile("[A-Za-z0-9_]+");
    private static final String DB_METADATA = "SDR_DB";

    public record Filtros(String patronClave, String patronTexto,
                          String idCentroCosto, String idArea,
                          String tipoArchivo, String idEmpresa) {}

    private final JdbcTemplate jdbc;

    public ArchivoConsultaRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<ArchivoFila> siguientes(String idCliente, Filtros filtros, String despues, int limite) {
        return consultar(idCliente, filtros, despues, limite, ">", "ASC");
    }

    public List<ArchivoFila> anteriores(String idCliente, Filtros filtros, String antes, int limite) {
        return consultar(idCliente, filtros, antes, limite, "<", "DESC");
    }

    private List<ArchivoFila> consultar(
            String idCliente,
            Filtros filtros,
            String cursor,
            int limite,
            String op,
            String orden) {

        String sufijo = resolverTablaCliente(idCliente);

        if (sufijo == null) {
            return List.of();
        }

        StringBuilder sql = new StringBuilder();
        List<Object> params = new ArrayList<>();

        sql.append("""
                SELECT TOP (%d)
                    a.clave_archivo,
                    ar.descr AS area,
                    cc.nombre AS centro_costos,
                    COALESCE(ec.descr, CAST(a.id_empresa AS varchar(100))) AS empresa,
                    COALESCE(sa.descr, CAST(a.id_status_archivo AS varchar(100))) AS status_archivo,
                    a.ref_cliente AS referencia,
                    a.descr_gral AS descripcion,

                    CAST(a.tipo_archivo AS varchar(10)) AS tipo_archivo,
                    COALESCE(sub.descr, CAST(a.id_subarea AS varchar(100)), '') AS subarea,
                    COALESCE(td.descr, CAST(a.id_documento AS varchar(150)), '') AS documento,
                    a.ubicacion AS ubicacion,

                    CASE
                        WHEN a.rango_inicial IS NOT NULL
                             AND a.rango_final IS NOT NULL
                            THEN CONCAT(a.rango_inicial, ' - ', a.rango_final)
                        WHEN a.rango_inicial IS NOT NULL
                            THEN CAST(a.rango_inicial AS varchar(50))
                        ELSE '-'
                    END AS numero,

                    CONVERT(varchar(10), a.fecha_inicial, 103) AS fecha_inicial,
                    CONVERT(varchar(10), a.fecha_destruccion, 103) AS fecha_destruccion,

                    a.libre_1,
                    a.libre_2,
                    a.libre_3,
                    a.descr_gral AS descripcion_general,
                    COALESCE(a.listado_cliente, a.rel_contenidos, '') AS listado_contenidos

                FROM %s.dbo.archivos_%s a

                LEFT JOIN %s.dbo.areas ar
                    ON ar.id_area = a.id_area

                LEFT JOIN %s.dbo.subareas sub
                    ON sub.id_area = a.id_area
                    AND sub.id_subarea = a.id_subarea

                LEFT JOIN %s.dbo.tipo_documentos td
                    ON td.id_documento = a.id_documento

                LEFT JOIN %s.dbo.centros_costos cc
                    ON cc.id_centro_costo = a.id_centro_costo
                    AND cc.id_cliente = a.id_cliente

                LEFT JOIN %s.dbo.empresas_clasif ec
                    ON ec.id_cliente = a.id_cliente
                    AND ec.id_empresa = a.id_empresa

                LEFT JOIN %s.dbo.status_archivo sa
                    ON sa.id_status_archivo = a.id_status_archivo

                WHERE 1 = 1
                """.formatted(
                        limite,
                        DB_METADATA,
                        sufijo,
                        DB_METADATA,
                        DB_METADATA,
                        DB_METADATA,
                        DB_METADATA,
                        DB_METADATA,
                        DB_METADATA
                ));

        if (filtros.patronClave() != null && !filtros.patronClave().isBlank()) {
            sql.append(" AND a.clave_archivo LIKE CAST(? AS varchar(160))");
            params.add(filtros.patronClave());
        }

        if (filtros.patronTexto() != null && !filtros.patronTexto().isBlank()) {
            sql.append("""
                    AND CONCAT(
                        a.clave_archivo, ' ',
                        a.descr_gral, ' ',
                        a.ref_cliente, ' ',
                        a.listado_cliente, ' ',
                        a.rel_contenidos, ' ',
                        a.observ_internas, ' ',
                        a.alias, ' ',
                        a.ubicacion
                    ) LIKE CAST(? AS varchar(160))
                    """);

            params.add(filtros.patronTexto());
        }

        if (filtros.idCentroCosto() != null && !filtros.idCentroCosto().isBlank()) {
            sql.append(" AND a.id_centro_costo = CAST(? AS varchar(50))");
            params.add(filtros.idCentroCosto().trim());
        }

        if (filtros.idArea() != null && !filtros.idArea().isBlank()) {
            sql.append(" AND a.id_area = CAST(? AS varchar(50))");
            params.add(filtros.idArea().trim());
        }

        if (filtros.tipoArchivo() != null && !filtros.tipoArchivo().isBlank()) {
            sql.append(" AND a.tipo_archivo = CAST(? AS varchar(50))");
            params.add(filtros.tipoArchivo().trim());
        }

        if (filtros.idEmpresa() != null && !filtros.idEmpresa().isBlank()) {
            sql.append(" AND a.id_empresa = CAST(? AS varchar(50))");
            params.add(filtros.idEmpresa().trim());
        }

        sql.append(" AND a.clave_archivo ")
           .append(op)
           .append(" CAST(? AS varchar(50))");

        params.add(cursor);

        sql.append(" ORDER BY a.clave_archivo ")
           .append(orden);

        return jdbc.query(
                sql.toString(),
                (rs, i) -> new ArchivoFila(
                        rs.getString("clave_archivo"),
                        rs.getString("area"),
                        rs.getString("centro_costos"),
                        rs.getString("empresa"),
                        rs.getString("status_archivo"),
                        rs.getString("referencia"),
                        rs.getString("descripcion"),

                        rs.getString("tipo_archivo"),
                        rs.getString("subarea"),
                        rs.getString("documento"),
                        rs.getString("ubicacion"),
                        rs.getString("numero"),
                        rs.getString("fecha_inicial"),
                        rs.getString("fecha_destruccion"),

                        rs.getString("libre_1"),
                        rs.getString("libre_2"),
                        rs.getString("libre_3"),
                        rs.getString("descripcion_general"),
                        rs.getString("listado_contenidos")
                ),
                params.toArray()
        );
    }


    private String resolverTablaCliente(String idCliente) {
        if (idCliente == null || idCliente.isBlank()) {
            throw new IllegalArgumentException("Cliente no informado.");
        }
        String limpio = idCliente.trim();
        if (!ID_CLIENTE_VALIDO.matcher(limpio).matches()) {
            throw new IllegalArgumentException("ID de cliente inválido.");
        }
        String sufijo = limpio.toLowerCase();

        List<Integer> existe = jdbc.query(
                "SELECT 1 FROM " + DB_METADATA + ".sys.tables WHERE LOWER(name) = ?",
                (rs, i) -> rs.getInt(1),
                "archivos_" + sufijo);
        return existe.isEmpty() ? null : sufijo;
    }

    // ---- Opciones para los filtros ----

    public List<OpcionFiltro> opcionesCentrosCosto(String idCliente) {
        String sql = """
            SELECT id_centro_costo, nombre
            FROM SDR_DB.dbo.centros_costos
            WHERE id_cliente = ?
            ORDER BY nombre
            """;
        return jdbc.query(sql, (rs, i) -> {
            String nombre = rs.getString("nombre");
            String id     = rs.getString("id_centro_costo");
            return new OpcionFiltro(id, nombre == null ? id : nombre);
        }, idCliente);
    }

    public List<OpcionFiltro> opcionesAreas(String idCliente) {
        String sql = """
            SELECT a.id_area, a.descr
            FROM SDR_DB.dbo.areas a
            WHERE a.id_area IN (
                SELECT ca.id_area
                FROM SDR_DB.dbo.clientes_areas ca
                WHERE ca.id_cliente = ?
            )
            ORDER BY a.descr
            """;
        return jdbc.query(sql, (rs, i) -> new OpcionFiltro(
                rs.getString("id_area"),
                rs.getString("descr")), idCliente.trim());
    }

    public List<OpcionFiltro> opcionesTiposArchivo(String idCliente) {
        return List.of(
                new OpcionFiltro("1", "Caja"),
                new OpcionFiltro("2", "Expediente"),
                new OpcionFiltro("3", "Documento"),
                new OpcionFiltro("4", "Grupo"),
                new OpcionFiltro("5", "Media")
        );
    }

    public List<OpcionFiltro> opcionesEmpresas(String idCliente) {
        String sql = """
            SELECT id_empresa, descr
            FROM SDR_DB.dbo.empresas_clasif
            WHERE id_cliente = ?
            ORDER BY descr
            """;
        return jdbc.query(sql, (rs, i) -> {
            String id = rs.getString("id_empresa");
            String descr = rs.getString("descr");
            return new OpcionFiltro(id, (descr == null || descr.isBlank()) ? id : descr);
        }, idCliente);
    }
}