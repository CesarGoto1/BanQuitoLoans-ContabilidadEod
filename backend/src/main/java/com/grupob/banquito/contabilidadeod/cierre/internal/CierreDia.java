package com.grupob.banquito.contabilidadeod.cierre.internal;

import com.grupob.banquito.contabilidadeod.cierre.EstadoCierre;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "cierresDia", schema = "contabilidadEod")
public class CierreDia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idCierre")
    private Integer idCierre;

    @NotNull
    @Column(name = "fechaNegocio")
    private LocalDate fechaNegocio;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "estadoCierre")
    private EstadoCierre estadoCierre;

    @NotNull
    @Column(name = "intentos")
    private Integer intentos;

    @NotNull
    @Column(name = "iniciadoEn")
    private OffsetDateTime iniciadoEn;

    @Column(name = "terminadoEn")
    private OffsetDateTime terminadoEn;

    @Size(max = 4000)
    @Column(name = "mensajeError")
    private String mensajeError;

    @NotNull
    @Column(name = "versionIntegridad")
    private Integer versionIntegridad;

    @NotNull
    @Size(max = 50)
    @Column(name = "usuarioCreacion", updatable = false)
    private String usuarioCreacion;

    @NotNull
    @Column(name = "fechaCreacion", updatable = false)
    private OffsetDateTime fechaCreacion;

    @Size(max = 50)
    @Column(name = "usuarioModificacion")
    private String usuarioModificacion;

    @Column(name = "fechaModificacion")
    private OffsetDateTime fechaModificacion;

    public CierreDia() {
    }

    public CierreDia(Integer idCierre) {
        this.idCierre = idCierre;
    }

    public Integer getIdCierre() {
        return idCierre;
    }

    public void setIdCierre(Integer idCierre) {
        this.idCierre = idCierre;
    }

    public LocalDate getFechaNegocio() {
        return fechaNegocio;
    }

    public void setFechaNegocio(LocalDate fechaNegocio) {
        this.fechaNegocio = fechaNegocio;
    }

    public EstadoCierre getEstadoCierre() {
        return estadoCierre;
    }

    public void setEstadoCierre(EstadoCierre estadoCierre) {
        this.estadoCierre = estadoCierre;
    }

    public Integer getIntentos() {
        return intentos;
    }

    public void setIntentos(Integer intentos) {
        this.intentos = intentos;
    }

    public OffsetDateTime getIniciadoEn() {
        return iniciadoEn;
    }

    public void setIniciadoEn(OffsetDateTime iniciadoEn) {
        this.iniciadoEn = iniciadoEn;
    }

    public OffsetDateTime getTerminadoEn() {
        return terminadoEn;
    }

    public void setTerminadoEn(OffsetDateTime terminadoEn) {
        this.terminadoEn = terminadoEn;
    }

    public String getMensajeError() {
        return mensajeError;
    }

    public void setMensajeError(String mensajeError) {
        this.mensajeError = mensajeError;
    }

    public Integer getVersionIntegridad() {
        return versionIntegridad;
    }

    public void setVersionIntegridad(Integer versionIntegridad) {
        this.versionIntegridad = versionIntegridad;
    }

    public String getUsuarioCreacion() {
        return usuarioCreacion;
    }

    public void setUsuarioCreacion(String usuarioCreacion) {
        this.usuarioCreacion = usuarioCreacion;
    }

    public OffsetDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(OffsetDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public String getUsuarioModificacion() {
        return usuarioModificacion;
    }

    public void setUsuarioModificacion(String usuarioModificacion) {
        this.usuarioModificacion = usuarioModificacion;
    }

    public OffsetDateTime getFechaModificacion() {
        return fechaModificacion;
    }

    public void setFechaModificacion(OffsetDateTime fechaModificacion) {
        this.fechaModificacion = fechaModificacion;
    }
}
