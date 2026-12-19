package com.grupob.banquito.contabilidadeod.cierre;

public interface EjecutorEtapa {

    TipoEtapa etapa();

    ResultadoEtapa ejecutar(ContextoEtapa contexto);
}
