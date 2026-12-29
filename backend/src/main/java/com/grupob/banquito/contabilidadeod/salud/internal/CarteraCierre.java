package com.grupob.banquito.contabilidadeod.salud.internal;

import com.grupob.banquito.contabilidadeod.contabilidad.EstadoCartera;
import java.time.LocalDate;
import java.util.List;

public interface CarteraCierre {

    List<OperacionCartera> listarVigentes(String usuario);

    List<Integer> listarConCuotasVencidas(LocalDate fecha, String usuario);

    List<CuotaVencidaCartera> listarCuotasVencidas(Integer idOperacion, LocalDate fecha, String usuario);

    void registrarMora(Integer idOperacion, LocalDate fecha, int diasMora, List<MoraCuotaCartera> moras, String usuario);

    void cambiarEstado(Integer idOperacion, EstadoCartera estadoCartera, String motivo, LocalDate fecha, String usuario);
}
