package com.grupob.banquito.contabilidadeod.publicacion.internal;

import com.grupob.banquito.contabilidadeod.contabilidad.AsientoInvalidoException;
import com.grupob.banquito.contabilidadeod.contabilidad.DesembolsoContable;
import com.grupob.banquito.contabilidadeod.contabilidad.EstadoCartera;
import com.grupob.banquito.contabilidadeod.contabilidad.MovimientoContableService;
import com.grupob.banquito.contabilidadeod.contabilidad.PagoContable;
import com.grupob.banquito.contabilidadeod.contabilidad.ResultadoAsiento;
import com.grupob.banquito.contabilidadeod.contabilidad.SolucionSaludContable;
import com.grupob.banquito.contabilidadeod.fechanegocio.FechaNegocioNoDisponibleException;
import com.grupob.banquito.contabilidadeod.fechanegocio.FechaNegocioService;
import com.grupob.banquito.contabilidadeod.grpc.ContabilidadEodGrpcGrpc;
import com.grupob.banquito.contabilidadeod.grpc.PeticionObtenerFechaNegocio;
import com.grupob.banquito.contabilidadeod.grpc.PeticionRegistrarDesembolso;
import com.grupob.banquito.contabilidadeod.grpc.PeticionRegistrarPago;
import com.grupob.banquito.contabilidadeod.grpc.PeticionRegistrarSolucionSalud;
import com.grupob.banquito.contabilidadeod.grpc.RespuestaObtenerFechaNegocio;
import com.grupob.banquito.contabilidadeod.grpc.RespuestaRegistrarAsiento;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.function.Supplier;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
public class ContabilidadEodGrpcController extends ContabilidadEodGrpcGrpc.ContabilidadEodGrpcImplBase {

    private final FechaNegocioService fechaNegocioService;
    private final MovimientoContableService movimientoContableService;

    public ContabilidadEodGrpcController(FechaNegocioService fechaNegocioService, MovimientoContableService movimientoContableService) {
        this.fechaNegocioService = fechaNegocioService;
        this.movimientoContableService = movimientoContableService;
    }

    @Override
    public void obtenerFechaNegocio(PeticionObtenerFechaNegocio peticion, StreamObserver<RespuestaObtenerFechaNegocio> observador) {
        responder(observador, () -> RespuestaObtenerFechaNegocio.newBuilder()
                .setFechaNegocio(fechaNegocioService.obtenerFechaActual().toString())
                .build());
    }

    @Override
    public void registrarDesembolso(PeticionRegistrarDesembolso peticion, StreamObserver<RespuestaRegistrarAsiento> observador) {
        responder(observador, () -> convertir(movimientoContableService.registrarDesembolso(new DesembolsoContable(
                peticion.getIdOperacion(), peticion.getNumeroOperacion(), LocalDate.parse(peticion.getFecha()),
                new BigDecimal(peticion.getMontoAprobado()), new BigDecimal(peticion.getMontoNeto()),
                new BigDecimal(peticion.getContribucionSolca())), usuario())));
    }

    @Override
    public void registrarPago(PeticionRegistrarPago peticion, StreamObserver<RespuestaRegistrarAsiento> observador) {
        responder(observador, () -> {
            if (peticion.getClavePago().isBlank()) {
                throw new IllegalArgumentException("La clave del pago es obligatoria.");
            }
            return convertir(movimientoContableService.registrarPago(new PagoContable(peticion.getClavePago(), peticion.getIdOperacion(),
                    peticion.getNumeroOperacion(), LocalDate.parse(peticion.getFecha()), EstadoCartera.valueOf(peticion.getEstadoCartera()),
                    monto(peticion.getCapital()), monto(peticion.getInteres()), monto(peticion.getMora()), monto(peticion.getSeguro()),
                    peticion.getEsRecuperacion()), usuario()));
        });
    }

    @Override
    public void registrarSolucionSalud(PeticionRegistrarSolucionSalud peticion, StreamObserver<RespuestaRegistrarAsiento> observador) {
        responder(observador, () -> {
            if (peticion.getClave().isBlank()) {
                throw new IllegalArgumentException("La clave de la solución es obligatoria.");
            }
            return convertir(movimientoContableService.registrarSolucionSalud(new SolucionSaludContable(peticion.getClave(),
                    peticion.getIdOperacion(), peticion.getNumeroOperacion(), LocalDate.parse(peticion.getFecha()), peticion.getDescripcion(),
                    EstadoCartera.valueOf(peticion.getEstadoAnterior()), monto(peticion.getCapitalAnterior()), monto(peticion.getInteres()),
                    monto(peticion.getMora()), monto(peticion.getSeguro())), usuario()));
        });
    }

    private <R> void responder(StreamObserver<R> observador, Supplier<R> accion) {
        R respuesta;
        try {
            respuesta = accion.get();
        } catch (FechaNegocioNoDisponibleException excepcion) {
            observador.onError(Status.UNAVAILABLE.withDescription(excepcion.getMessage()).asRuntimeException());
            return;
        } catch (AsientoInvalidoException excepcion) {
            observador.onError(Status.FAILED_PRECONDITION.withDescription(excepcion.getMessage()).asRuntimeException());
            return;
        } catch (IllegalArgumentException | DateTimeParseException excepcion) {
            observador.onError(Status.INVALID_ARGUMENT.withDescription("Datos no válidos: " + excepcion.getMessage()).asRuntimeException());
            return;
        }
        observador.onNext(respuesta);
        observador.onCompleted();
    }

    private RespuestaRegistrarAsiento convertir(ResultadoAsiento resultado) {
        return RespuestaRegistrarAsiento.newBuilder()
                .setIdAsiento(resultado.idAsiento())
                .setTipoAsiento(resultado.tipoAsiento().name())
                .setTotalDebito(resultado.totalDebito().toPlainString())
                .setTotalCredito(resultado.totalCredito().toPlainString())
                .setRepetido(resultado.repetido())
                .build();
    }

    private BigDecimal monto(String valor) {
        return valor == null || valor.isBlank() ? BigDecimal.ZERO : new BigDecimal(valor);
    }

    private String usuario() {
        return UsuarioGrpcInterceptor.USUARIO.get();
    }
}
