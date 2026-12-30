package com.safedata.sdr.solicitudes.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Cliente de MetaData expuesto al portal mediante vw_portal_clientes.
 * Solo lectura: no se persiste desde el portal.
 */
@Entity
@Table(name = "consulta_clientes")
public class Cliente {

    @Id
    @Column(name = "id_cliente", length = 6)
    private String idCliente;

    /** Nombre comercial corto: "TERMOLITA", "NISSAN POLANCO", … */
    @Column(name = "nombre", length = 200)
    private String nombre;

    /** Razón social legal: "TERMOLITA S.A.P.I. DE C.V.", … */
    @Column(name = "razon_social", length = 300)
    private String razonSocial;

    public String getIdCliente() { return idCliente; }
    public void setIdCliente(String idCliente) { this.idCliente = idCliente; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getRazonSocial() { return razonSocial; }
    public void setRazonSocial(String razonSocial) { this.razonSocial = razonSocial; }

    /**
     * Etiqueta para los <option> del combo:
     *   - "A000 · TERMOLITA"                          (si nombre == razón social)
     *   - "A001 · CANTAROS RESTAURANT — NEVADA ALIMENTOS S. A. de C.V."  (si difieren)
     *   - "A000"                                       (si falta el nombre)
     */
    public String getEtiqueta() {
        return idCliente;
    }
}