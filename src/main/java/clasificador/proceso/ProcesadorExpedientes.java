package clasificador.proceso;

import clasificador.dominio.Decision;
import clasificador.dominio.Documento;
import clasificador.dominio.Expediente;
import clasificador.dominio.Incidencia;
import clasificador.dominio.Nif;
import clasificador.dominio.Resultado;
import clasificador.dominio.TipoDocumento;

import java.text.Normalizer;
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
            Map<Boolean, List<Documento>> porEsDua = delMrn.stream()
                    .collect(Collectors.partitioningBy(documento -> documento.tipo() == TipoDocumento.DUA));
            List<Documento> dua = resolverVersiones(descartarCopias(porEsDua.get(true), incidencias), incidencias);
            List<Documento> coherentes = comprobarNif(dua, porEsDua.get(false), incidencias);
            List<Documento> archivables = new ArrayList<>(dua);
            archivables.addAll(resolverVersiones(descartarCopias(coherentes, incidencias), incidencias));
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

    private static List<Documento> comprobarNif(List<Documento> dua, List<Documento> documentos,
            List<Incidencia> incidencias) {
        if (dua.isEmpty()) {
            if (documentos.stream().map(Documento::nif).distinct().count() <= 1) {
                return documentos;
            }
            for (Documento documento : documentos) {
                incidencias.add(revision(documento,
                        "NIF distintos en el expediente y sin un único DUA que indique el cliente"));
            }
            return List.of();
        }

        Nif nifDua = dua.get(0).nif();
        List<Documento> coherentes = new ArrayList<>();
        for (Documento documento : documentos) {
            if (documento.nif().equals(nifDua)) {
                coherentes.add(documento);
            } else {
                incidencias.add(revision(documento, "NIF " + documento.nif().valor()
                        + " distinto al del DUA del expediente " + documento.mrn().valor() + ": " + nifDua.valor()));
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
        Map<TipoDocumento, List<Documento>> porTipo = documentos.stream()
                .collect(Collectors.groupingBy(Documento::tipo, TreeMap::new, Collectors.toList()));

        List<Documento> resueltos = new ArrayList<>();
        for (List<Documento> versiones : porTipo.values()) {
            Map<Boolean, List<Documento>> porNota = versiones.stream()
                    .collect(Collectors.partitioningBy(ProcesadorExpedientes::esRectificacion));
            List<Documento> rectificaciones = porNota.get(true);
            List<Documento> originales = porNota.get(false);

            if (versiones.size() == 1) {
                resueltos.add(versiones.get(0));
            } else if (originales.size() == 1 && rectificaciones.size() == 1) {
                resueltos.add(rectificaciones.get(0));
                incidencias.add(new Incidencia(originales.get(0).fichero(), Decision.DESCARTADO,
                        "sustituido por la rectificación " + rectificaciones.get(0).fichero()));
            } else {
                for (Documento version : versiones) {
                    incidencias.add(revision(version, "versiones distintas de " + version.tipo()
                            + " que no son un original y su rectificación"));
                }
            }
        }
        return resueltos;
    }

    private static boolean esRectificacion(Documento documento) {
        String sinTildes = Normalizer.normalize(documento.nota(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toUpperCase(Locale.ROOT).startsWith("RECTIFICACION");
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
