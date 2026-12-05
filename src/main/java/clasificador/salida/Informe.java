package clasificador.salida;

import clasificador.dominio.Decision;
import clasificador.dominio.Documento;
import clasificador.dominio.Expediente;
import clasificador.dominio.Incidencia;
import clasificador.dominio.TipoDocumento;
import clasificador.proceso.Clasificacion;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

public final class Informe {

    private Informe() {
    }

    public static String generar(Clasificacion clasificacion) {
        List<Expediente> expedientes = clasificacion.expedientes();
        List<Incidencia> incidencias = clasificacion.incidencias();
        long completos = expedientes.stream().filter(Expediente::completo).count();
        String porDecision = Arrays.stream(Decision.values())
                .map(decision -> etiqueta(decision).toLowerCase(Locale.ROOT) + ": "
                        + incidencias.stream().filter(incidencia -> incidencia.decision() == decision).count())
                .collect(Collectors.joining(", "));

        StringBuilder texto = new StringBuilder();
        texto.append("# Informe de clasificación\n\n");
        texto.append("- Expedientes: ").append(expedientes.size())
                .append(" (completos: ").append(completos)
                .append(", incompletos: ").append(expedientes.size() - completos).append(")\n");
        texto.append("- Incidencias: ").append(incidencias.size()).append(" (").append(porDecision).append(")\n\n");

        texto.append("## Expedientes\n\n");
        texto.append("| Cliente | NIF | MRN | Estado | Encontrados | Ausentes |\n");
        texto.append("|---|---|---|---|---|---|\n");
        for (Expediente expediente : expedientes) {
            String nif = expediente.nif().valor();
            String mrn = expediente.mrn().valor();
            String encontrados = expediente.documentos().stream()
                    .map(Documento::tipo)
                    .map(TipoDocumento::name)
                    .collect(Collectors.joining(", "));
            String ausentes = expediente.completo()
                    ? "—"
                    : expediente.faltan().stream()
                            .map(tipo -> enRevision(expediente, tipo, incidencias)
                                    ? tipo.name() + " (en revisión)"
                                    : tipo.name())
                            .collect(Collectors.joining(", "));
            texto.append("| ").append(celda(expediente.cliente()))
                    .append(" | ").append(nif)
                    .append(" | [").append(mrn).append("](archivo/").append(nif).append('/').append(mrn).append("/)")
                    .append(" | ").append(expediente.completo() ? "Completo" : "Incompleto")
                    .append(" | ").append(encontrados)
                    .append(" | ").append(ausentes)
                    .append(" |\n");
        }

        texto.append("\n## Incidencias\n\n");
        texto.append("| Fichero | Problema | Decisión |\n");
        texto.append("|---|---|---|\n");
        for (Incidencia incidencia : incidencias) {
            texto.append("| `").append(celda(incidencia.fichero())).append('`')
                    .append(" | ").append(celda(incidencia.motivo()))
                    .append(" | ").append(etiqueta(incidencia.decision()))
                    .append(" |\n");
        }
        return texto.toString();
    }

    private static boolean enRevision(Expediente expediente, TipoDocumento tipo, List<Incidencia> incidencias) {
        return incidencias.stream().anyMatch(incidencia -> incidencia.decision() == Decision.REVISION_MANUAL
                && incidencia.mrn().equals(Optional.of(expediente.mrn()))
                && incidencia.tipo().equals(Optional.of(tipo)));
    }

    private static String celda(String texto) {
        return texto.replace("|", "\\|");
    }

    private static String etiqueta(Decision decision) {
        return switch (decision) {
            case ARCHIVADO -> "Archivado";
            case REVISION_MANUAL -> "Revisión manual";
            case DESCARTADO -> "Descartado";
        };
    }
}
