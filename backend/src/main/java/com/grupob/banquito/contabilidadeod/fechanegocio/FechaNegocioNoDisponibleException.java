package com.grupob.banquito.contabilidadeod.fechanegocio;

public class FechaNegocioNoDisponibleException extends RuntimeException {

    public FechaNegocioNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
