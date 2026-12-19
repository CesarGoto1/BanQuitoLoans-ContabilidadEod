package com.grupob.banquito.contabilidadeod.cierre;

public enum TipoEtapa {
    RECAUDACION(1),
    DEVENGO(2),
    MORA(3),
    CLASIFICACION(4),
    PROVISIONES(5),
    FOTOGRAFIA(6);

    private final int orden;

    TipoEtapa(int orden) {
        this.orden = orden;
    }

    public int getOrden() {
        return orden;
    }
}
