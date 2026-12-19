package com.grupob.banquito.contabilidadeod;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularidadTest {

    @Test
    void verificaLaEstructuraDeModulos() {
        ApplicationModules.of(ContabilidadEodApplication.class).verify();
    }
}
