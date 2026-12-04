package clasificador.proceso;

import clasificador.dominio.Documento;
import clasificador.dominio.Expediente;
import clasificador.dominio.Incidencia;
import clasificador.dominio.Resultado;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public final class ProcesadorExpedientes {

    private ProcesadorExpedientes() {
    }

    public static Clasificacion procesar(List<Resultado> resultados) {
        List<Documento> documentos = new ArrayList<>();
        List<Incidencia> incidencias = new ArrayList<>();
        for (Resultado resultado : resultados) {
            switch (resultado) {
                case Documento documento -> documentos.add(documento);
                case Incidencia incidencia -> incidencias.add(incidencia);
            }
        }

        Map<String, List<Documento>> porMrn = documentos.stream()
                .collect(Collectors.groupingBy(documento -> documento.mrn().valor(), TreeMap::new,
                        Collectors.toList()));

        List<Expediente> expedientes = porMrn.values().stream()
                .map(ProcesadorExpedientes::crearExpediente)
                .sorted(Comparator.comparing((Expediente expediente) -> expediente.nif().valor())
                        .thenComparing(expediente -> expediente.mrn().valor()))
                .toList();

        incidencias.sort(Comparator.comparing(Incidencia::fichero));
        return new Clasificacion(expedientes, List.copyOf(incidencias));
    }

    private static Expediente crearExpediente(List<Documento> documentos) {
        Documento primero = documentos.get(0);
        return new Expediente(primero.nif(), primero.cliente(), primero.mrn(), documentos);
    }
}
