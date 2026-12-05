package clasificador.lectura;

import clasificador.dominio.Decision;
import clasificador.dominio.Documento;
import clasificador.dominio.Incidencia;
import clasificador.dominio.Mrn;
import clasificador.dominio.Nif;
import clasificador.dominio.Resultado;
import clasificador.dominio.TipoDocumento;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

public final class ValidadorDocumento {

    private static final List<String> OBLIGATORIOS = List.of("TIPO", "MRN", "FECHA", "NIF-CLIENTE", "CLIENTE");

    private ValidadorDocumento() {
    }

    public static Resultado validar(String fichero, String contenido) {
        Map<String, String> campos = ParserCampos.parsear(contenido);
        String textoTipo = campos.getOrDefault("TIPO", "").toUpperCase(Locale.ROOT);
        String textoMrn = campos.getOrDefault("MRN", "").toUpperCase(Locale.ROOT);
        Optional<TipoDocumento> tipo = TipoDocumento.desde(textoTipo);
        Optional<Mrn> mrn = Mrn.desde(textoMrn);
        Function<String, Incidencia> revision =
                motivo -> new Incidencia(fichero, Decision.REVISION_MANUAL, motivo, mrn, tipo);

        List<String> ausentes = OBLIGATORIOS.stream()
                .filter(clave -> campos.getOrDefault(clave, "").isEmpty())
                .toList();
        String faltan = "faltan campos obligatorios: " + String.join(", ", ausentes);
        if (ausentes.size() == OBLIGATORIOS.size()) {
            return new Incidencia(fichero, Decision.DESCARTADO, faltan);
        }
        if (!ausentes.isEmpty()) {
            return revision.apply(faltan);
        }

        if (tipo.isEmpty()) {
            return revision.apply("tipo no admitido: " + textoTipo);
        }
        if (mrn.isEmpty()) {
            return revision.apply("MRN con formato no válido: " + textoMrn);
        }

        String textoNif = campos.get("NIF-CLIENTE").toUpperCase(Locale.ROOT);
        if (!Nif.tieneFormatoValido(textoNif)) {
            return revision.apply("NIF con formato no válido: " + textoNif);
        }
        if (!Nif.tieneLetraValida(textoNif)) {
            return revision.apply("NIF con letra de control incorrecta: " + textoNif);
        }

        LocalDate fecha;
        try {
            fecha = LocalDate.parse(campos.get("FECHA"));
        } catch (DateTimeParseException e) {
            return revision.apply("fecha no válida: " + campos.get("FECHA"));
        }

        return new Documento(fichero, tipo.get(), mrn.get(), new Nif(textoNif), campos.get("CLIENTE"), fecha,
                campos.getOrDefault("NOTA", ""), contenido);
    }
}
