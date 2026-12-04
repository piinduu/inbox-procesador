package clasificador.proceso;

import clasificador.dominio.Expediente;
import clasificador.dominio.Incidencia;

import java.util.List;

public record Clasificacion(List<Expediente> expedientes, List<Incidencia> incidencias) {
}
