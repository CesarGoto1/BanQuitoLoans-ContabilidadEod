package com.grupob.banquito.contabilidadeod.cierre;

import java.time.LocalDate;

public record ContextoEtapa(Integer idCierre, LocalDate fecha, String usuario) {
}
