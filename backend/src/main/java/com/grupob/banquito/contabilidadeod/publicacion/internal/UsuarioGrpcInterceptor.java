package com.grupob.banquito.contabilidadeod.publicacion.internal;

import io.grpc.Context;
import io.grpc.Contexts;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import org.springframework.grpc.server.GlobalServerInterceptor;
import org.springframework.stereotype.Component;

@Component
@GlobalServerInterceptor
public class UsuarioGrpcInterceptor implements ServerInterceptor {

    public static final Context.Key<String> USUARIO = Context.key("usuario");

    private static final Metadata.Key<String> CABECERA_IDENTIFICACION =
            Metadata.Key.of("x-identificacion", Metadata.ASCII_STRING_MARSHALLER);
    private static final String USUARIO_SISTEMA = "sistema";

    @Override
    public <P, R> ServerCall.Listener<P> interceptCall(ServerCall<P, R> llamada, Metadata cabeceras, ServerCallHandler<P, R> siguiente) {
        String identificacion = cabeceras.get(CABECERA_IDENTIFICACION);
        String usuario = identificacion == null || identificacion.isBlank() ? USUARIO_SISTEMA : identificacion;
        return Contexts.interceptCall(Context.current().withValue(USUARIO, usuario), llamada, cabeceras, siguiente);
    }
}
