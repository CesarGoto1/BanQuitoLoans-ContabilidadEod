package com.grupob.banquito.contabilidadeod.cierre.internal;

import com.grupob.banquito.contabilidadeod.cierre.EstadoEjecucion;
import com.grupob.banquito.contabilidadeod.cierre.TipoEtapa;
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
import java.time.OffsetDateTime;

@Entity
@Table(name = "ejecucionesEtapa", schema = "contabilidadEod")
public class EjecucionEtapa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idEjecucion")
    private Integer idEjecucion;

    @NotNull
    @Column(name = "idCierre")
    private Integer idCierre;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "etapa")
    private TipoEtapa etapa;

    @NotNull
    @Column(name = "intento")
    private Integer intento;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "estado")
    private EstadoEjecucion estado;

    @Size(max = 40)
    @Column(name = "confirmadoPorServicio")
    private String confirmadoPorServicio;

    @NotNull
    @Column(name = "iniciadoEn")
    private OffsetDateTime iniciadoEn;

    @Column(name = "finalizadoEn")
    private OffsetDateTime finalizadoEn;

    @NotNull
    @Size(max = 130)
    @Column(name = "claveIdempotencia")
    private String claveIdempotencia;

    @Size(max = 4000)
    @Column(name = "mensajeError")
    private String mensajeError;

    @Size(max = 4000)
    @Column(name = "resultado")
    private String resultado;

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

    public EjecucionEtapa() {
    }

    public EjecucionEtapa(Integer idEjecucion) {
        this.idEjecucion = idEjecucion;
    }

    public Integer getIdEjecucion() {
        return idEjecucion;
    }

    public void setIdEjecucion(Integer idEjecucion) {
        this.idEjecucion = idEjecucion;
    }

    public Integer getIdCierre() {
        return idCierre;
    }

    public void setIdCierre(Integer idCierre) {
        this.idCierre = idCierre;
    }

    public TipoEtapa getEtapa() {
        return etapa;
    }

    public void setEtapa(TipoEtapa etapa) {
        this.etapa = etapa;
    }

    public Integer getIntento() {
        return intento;
    }

    public void setIntento(Integer intento) {
        this.intento = intento;
    }

    public EstadoEjecucion getEstado() {
        return estado;
    }

    public void setEstado(EstadoEjecucion estado) {
        this.estado = estado;
    }

    public String getConfirmadoPorServicio() {
        return confirmadoPorServicio;
    }

    public void setConfirmadoPorServicio(String confirmadoPorServicio) {
        this.confirmadoPorServicio = confirmadoPorServicio;
    }

    public OffsetDateTime getIniciadoEn() {
        return iniciadoEn;
    }

    public void setIniciadoEn(OffsetDateTime iniciadoEn) {
        this.iniciadoEn = iniciadoEn;
    }

    public OffsetDateTime getFinalizadoEn() {
        return finalizadoEn;
    }

    public void setFinalizadoEn(OffsetDateTime finalizadoEn) {
        this.finalizadoEn = finalizadoEn;
    }

    public String getClaveIdempotencia() {
        return claveIdempotencia;
    }

    public void setClaveIdempotencia(String claveIdempotencia) {
        this.claveIdempotencia = claveIdempotencia;
    }

    public String getMensajeError() {
        return mensajeError;
    }

    public void setMensajeError(String mensajeError) {
        this.mensajeError = mensajeError;
    }

    public String getResultado() {
        return resultado;
    }

    public void setResultado(String resultado) {
        this.resultado = resultado;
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
