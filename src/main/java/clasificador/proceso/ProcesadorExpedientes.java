package clasificador.proceso;

import clasificador.dominio.Decision;
import clasificador.dominio.Documento;
import clasificador.dominio.Expediente;
import clasificador.dominio.Incidencia;
import clasificador.dominio.Nif;
import clasificador.dominio.Resultado;
import clasificador.dominio.TipoDocumento;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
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

        documentos.sort(Comparator.comparing(Documento::fichero));
        Map<String, List<Documento>> porMrn = documentos.stream()
                .collect(Collectors.groupingBy(documento -> documento.mrn().valor(), TreeMap::new,
                        Collectors.toList()));

        List<Expediente> expedientes = new ArrayList<>();
        for (List<Documento> delMrn : porMrn.values()) {
            List<Documento> coherentes = comprobarNif(delMrn, incidencias);
            List<Documento> sinCopias = descartarCopias(coherentes, incidencias);
            List<Documento> archivables = resolverVersiones(sinCopias, incidencias);
            if (!archivables.isEmpty()) {
                avisarFechasDeOtroAnio(archivables, incidencias);
                expedientes.add(crearExpediente(archivables));
            }
        }

        expedientes.sort(Comparator.comparing((Expediente expediente) -> expediente.nif().valor())
                .thenComparing(expediente -> expediente.mrn().valor()));
        incidencias.sort(Comparator.comparing(Incidencia::fichero));
        return new Clasificacion(List.copyOf(expedientes), List.copyOf(incidencias));
    }

    private static List<Documento> comprobarNif(List<Documento> documentos, List<Incidencia> incidencias) {
        if (documentos.stream().map(Documento::nif).distinct().count() == 1) {
            return documentos;
        }

        List<Nif> nifsDua = documentos.stream()
                .filter(documento -> documento.tipo() == TipoDocumento.DUA)
                .map(Documento::nif)
                .distinct()
                .toList();
        if (nifsDua.size() != 1) {
            for (Documento documento : documentos) {
                incidencias.add(revision(documento,
                        "NIF distintos en el expediente y sin un DUA que indique el cliente"));
            }
            return List.of();
        }

        Nif nifDua = nifsDua.get(0);
        List<Documento> coherentes = new ArrayList<>();
        for (Documento documento : documentos) {
            if (documento.nif().equals(nifDua)) {
                coherentes.add(documento);
            } else {
                incidencias.add(revision(documento, "NIF " + documento.nif().valor()
                        + " distinto al del DUA del expediente: " + nifDua.valor()));
            }
        }
        return coherentes;
    }

    private static List<Documento> descartarCopias(List<Documento> documentos, List<Incidencia> incidencias) {
        List<Documento> unicos = new ArrayList<>();
        for (Documento documento : documentos) {
            Optional<Documento> original = unicos.stream()
                    .filter(unico -> unico.contenido().equals(documento.contenido()))
                    .findFirst();
            if (original.isPresent()) {
                incidencias.add(new Incidencia(documento.fichero(), Decision.DESCARTADO,
                        "copia idéntica de " + original.get().fichero()));
            } else {
                unicos.add(documento);
            }
        }
        return unicos;
    }

    private static List<Documento> resolverVersiones(List<Documento> documentos, List<Incidencia> incidencias) {
        List<Documento> resueltos = new ArrayList<>();
        for (Documento documento : documentos) {
            List<Documento> versiones = documentos.stream()
                    .filter(otro -> otro.tipo() == documento.tipo())
                    .toList();
            List<Documento> rectificaciones = versiones.stream()
                    .filter(version -> version.nota().toUpperCase(Locale.ROOT).startsWith("RECTIFICACION"))
                    .toList();

            if (versiones.size() == 1) {
                resueltos.add(documento);
            } else if (rectificaciones.size() != 1) {
                incidencias.add(revision(documento,
                        "versiones distintas de " + documento.tipo() + " sin una única rectificación"));
            } else if (rectificaciones.get(0).equals(documento)) {
                resueltos.add(documento);
            } else {
                incidencias.add(new Incidencia(documento.fichero(), Decision.DESCARTADO,
                        "sustituido por la rectificación " + rectificaciones.get(0).fichero()));
            }
        }
        return resueltos;
    }

    private static void avisarFechasDeOtroAnio(List<Documento> documentos, List<Incidencia> incidencias) {
        for (Documento documento : documentos) {
            if (documento.fecha().getYear() != documento.mrn().anio()) {
                incidencias.add(new Incidencia(documento.fichero(), Decision.ARCHIVADO,
                        "fecha " + documento.fecha() + " de un año distinto al del MRN: " + documento.mrn().anio()));
            }
        }
    }

    private static Expediente crearExpediente(List<Documento> documentos) {
        Documento primero = documentos.get(0);
        return new Expediente(primero.nif(), primero.cliente(), primero.mrn(), documentos);
    }

    private static Incidencia revision(Documento documento, String motivo) {
        return new Incidencia(documento.fichero(), Decision.REVISION_MANUAL, motivo);
    }
}
