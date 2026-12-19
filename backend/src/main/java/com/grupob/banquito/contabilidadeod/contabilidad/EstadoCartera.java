package com.grupob.banquito.contabilidadeod.contabilidad;

public enum EstadoCartera {
    POR_VENCER(CodigoCuenta.CARTERA_POR_VENCER),
    VENCIDA(CodigoCuenta.CARTERA_VENCIDA),
    EN_LITIGIO(CodigoCuenta.CARTERA_EN_LITIGIO),
    CASTIGADA(CodigoCuenta.CARTERA_CASTIGADA),
    CANCELADA(CodigoCuenta.CARTERA_POR_VENCER);

    private final CodigoCuenta cuentaCartera;

    EstadoCartera(CodigoCuenta cuentaCartera) {
        this.cuentaCartera = cuentaCartera;
    }

    public CodigoCuenta getCuentaCartera() {
        return cuentaCartera;
    }
}
