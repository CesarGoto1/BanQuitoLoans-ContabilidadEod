package com.grupob.banquito.contabilidadeod.contabilidad.internal;

import com.grupob.banquito.contabilidadeod.contabilidad.TipoAsiento;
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
@Table(name = "asientosContables", schema = "contabilidadEod")
public class AsientoContable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idAsiento")
    private Integer idAsiento;

    @NotNull
    @Column(name = "fechaAsiento")
    private LocalDate fechaAsiento;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "tipoAsiento")
    private TipoAsiento tipoAsiento;

    @Column(name = "idOperacion")
    private Integer idOperacion;

    @Column(name = "idCierre")
    private Integer idCierre;

    @NotNull
    @Size(max = 130)
    @Column(name = "claveIdempotencia")
    private String claveIdempotencia;

    @Size(max = 4000)
    @Column(name = "descripcion")
    private String descripcion;

    @NotNull
    @Column(name = "creadoEn")
    private OffsetDateTime creadoEn;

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

    public AsientoContable() {
    }

    public AsientoContable(Integer idAsiento) {
        this.idAsiento = idAsiento;
    }

    public Integer getIdAsiento() {
        return idAsiento;
    }

    public void setIdAsiento(Integer idAsiento) {
        this.idAsiento = idAsiento;
    }

    public LocalDate getFechaAsiento() {
        return fechaAsiento;
    }

    public void setFechaAsiento(LocalDate fechaAsiento) {
        this.fechaAsiento = fechaAsiento;
    }

    public TipoAsiento getTipoAsiento() {
        return tipoAsiento;
    }

    public void setTipoAsiento(TipoAsiento tipoAsiento) {
        this.tipoAsiento = tipoAsiento;
    }

    public Integer getIdOperacion() {
        return idOperacion;
    }

    public void setIdOperacion(Integer idOperacion) {
        this.idOperacion = idOperacion;
    }

    public Integer getIdCierre() {
        return idCierre;
    }

    public void setIdCierre(Integer idCierre) {
        this.idCierre = idCierre;
    }

    public String getClaveIdempotencia() {
        return claveIdempotencia;
    }

    public void setClaveIdempotencia(String claveIdempotencia) {
        this.claveIdempotencia = claveIdempotencia;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public OffsetDateTime getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(OffsetDateTime creadoEn) {
        this.creadoEn = creadoEn;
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
